package dev.aicompanion.mod.network;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.voice.SpeechInput;
import dev.aicompanion.mod.voice.MicrophoneSensitivityGate;
import dev.aicompanion.mod.voice.SttFailureHandler;
import dev.aicompanion.mod.voice.VoiceNoiseFilter;
import dev.aicompanion.mod.voice.VoiceRuntimeConfig;
import dev.aicompanion.mod.voice.VoiceRuntimeDiagnostics;
import dev.aicompanion.mod.voice.VoiceTranscriptDeduplicator;
import dev.aicompanion.mod.voice.VoiceTranscriptSanitizer;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class VoiceNetworking {
    private static final ExecutorService VOICE_IO_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-voice-io");
        thread.setDaemon(true);
        return thread;
    });
    private static final VoiceTranscriptDeduplicator TRANSCRIPT_DEDUPLICATOR = new VoiceTranscriptDeduplicator();
    private static final ConcurrentMap<java.util.UUID, MicrophoneSensitivityGate> MICROPHONE_GATES = new ConcurrentHashMap<>();
    private static final ConcurrentMap<java.util.UUID, SttFailureHandler> STT_FAILURE_HANDLERS = new ConcurrentHashMap<>();
    private static final String TRANSCRIPT_ROUTE_FAILED = dev.aicompanion.mod.dialogue.ResponseTemplateLoader.getFirst("voice.transcript_route_failed", "음성 입력을 동료에게 전달하지 못했어. 동료를 먼저 소환해줘.");
    private static final String TRANSCRIPT_ROUTED_PREFIX = "음성 입력 전달됨: ";
    private static final String AUDIO_RECEIVED = "음성 입력 받았어. 바로 들어볼게.";
    private static final String STT_API_KEY_MISSING = dev.aicompanion.mod.dialogue.ResponseTemplateLoader.getFirst("voice.stt_api_key_missing", "STT를 쓰려면 OpenAI API 키가 게임 환경에서 보여야 해.");
    private static final String STT_FAILED = dev.aicompanion.mod.dialogue.ResponseTemplateLoader.getFirst("voice.stt_failed", "음성을 이해하지 못했어. 다시 조금 더 또렷하게 말해줘.");
    private static final String STT_RESULT_PREFIX = "음성 전사: ";
    private static final String AUDIO_ROUTE_FAILED = dev.aicompanion.mod.dialogue.ResponseTemplateLoader.getFirst("voice.audio_route_failed", "음성 전사를 동료에게 전달하지 못했어. 동료를 먼저 소환해줘.");

    private VoiceNetworking() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(VoiceAudioC2SPayload.ID, VoiceAudioC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(VoiceTranscriptC2SPayload.ID, VoiceTranscriptC2SPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(VoicePlaybackS2CPayload.ID, VoicePlaybackS2CPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(VoiceTranscriptC2SPayload.ID, (payload, context) ->
            context.server().execute(() -> handleTranscript(context.player(), payload))
        );
        ServerPlayNetworking.registerGlobalReceiver(VoiceAudioC2SPayload.ID, (payload, context) ->
            handleAudio(context.player(), payload)
        );

        // Clean up per-player state when a player disconnects
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            java.util.UUID uuid = handler.player.getUuid();
            MICROPHONE_GATES.remove(uuid);
            STT_FAILURE_HANDLERS.remove(uuid);
        });
    }

    private static void handleTranscript(ServerPlayerEntity player, VoiceTranscriptC2SPayload payload) {
        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(
            new SpeechInput(payload.transcript(), payload.locale(), 1.0D),
            config
        );
        if (sanitized.isEmpty()) {
            player.sendMessage(Text.literal(TRANSCRIPT_ROUTE_FAILED), false);
            return;
        }
        if (isDuplicateTranscript(player, sanitized.get())) {
            return;
        }

        boolean routed = AiCompanionMod.VOICE_SYSTEM.acceptTranscript(player, sanitized.get());
        if (!routed) {
            player.sendMessage(Text.literal(TRANSCRIPT_ROUTE_FAILED), false);
            return;
        }
        VoiceRuntimeDiagnostics.INSTANCE.recordTranscriptRouted();
    }

    private static void handleAudio(ServerPlayerEntity player, VoiceAudioC2SPayload payload) {
        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();
        if (config.apiKey().isEmpty()) {
            player.sendMessage(Text.literal(STT_API_KEY_MISSING), false);
            return;
        }
        if (shouldDropRawAudio(player, payload.audioBytes(), config)) {
            VoiceRuntimeDiagnostics.INSTANCE.recordTranscriptSuppressed();
            return;
        }

        long startedAt = System.currentTimeMillis();
        VoiceRuntimeDiagnostics.INSTANCE.recordAudioReceived(startedAt);
        VoiceRuntimeDiagnostics.INSTANCE.recordAudioAcknowledged(startedAt);

        CompletableFuture
            .supplyAsync(() -> AiCompanionMod.VOICE_SYSTEM.speechToText().transcribe(payload.audioBytes()), VOICE_IO_EXECUTOR)
            .thenApply(result -> {
                VoiceRuntimeDiagnostics.INSTANCE.recordSttCompleted(startedAt);
                return result.flatMap(input -> VoiceTranscriptSanitizer.sanitize(input, config));
            })
            .exceptionally(throwable -> {
                VoiceRuntimeDiagnostics.INSTANCE.recordSttCompleted(startedAt);
                recordSttFailure(player, SttFailureHandler.SttFailureReason.ERROR);
                AiCompanionMod.LOGGER.warn("Voice transcription task failed.", throwable);
                return Optional.empty();
            })
            .thenAccept(result -> {
                var server = player.getServer();
                if (server != null) {
                    server.execute(() -> finishAudioHandling(player, result));
                } else {
                    AiCompanionMod.LOGGER.warn("Player server is null when finishing audio handling");
                }
            });
    }

    private static void finishAudioHandling(ServerPlayerEntity player, Optional<SpeechInput> result) {
        if (result.isEmpty()) {
            recordSttFailure(player, SttFailureHandler.SttFailureReason.EMPTY_RESULT);
            player.sendMessage(Text.literal(STT_FAILED), false);
            return;
        }
        if (isDuplicateTranscript(player, result.get())) {
            return;
        }

        boolean routed = AiCompanionMod.VOICE_SYSTEM.acceptTranscript(player, result.get());
        if (!routed) {
            recordSttFailure(player, SttFailureHandler.SttFailureReason.ERROR);
            player.sendMessage(Text.literal(AUDIO_ROUTE_FAILED), false);
            return;
        }
        sttFailureHandler(player).resetFailureCount();
        VoiceRuntimeDiagnostics.INSTANCE.recordTranscriptRouted();
    }

    static boolean shouldSuppressTranscriptForTest(ServerPlayerEntity player, SpeechInput input, long now) {
        return TRANSCRIPT_DEDUPLICATOR.shouldSuppress(player == null ? null : player.getUuid(), input, now);
    }

    static boolean shouldEchoTranscriptToPlayer(boolean subtitleRepliesEnabled, SpeechInput input) {
        return false;
    }

    static void resetTranscriptDeduplicatorForTest() {
        TRANSCRIPT_DEDUPLICATOR.resetForTest();
    }

    private static boolean isDuplicateTranscript(ServerPlayerEntity player, SpeechInput input) {
        if (player == null) {
            return false;
        }
        boolean duplicate = TRANSCRIPT_DEDUPLICATOR.shouldSuppress(player.getUuid(), input, System.currentTimeMillis());
        if (duplicate) {
            VoiceRuntimeDiagnostics.INSTANCE.recordTranscriptSuppressed();
            AiCompanionMod.LOGGER.info("Duplicate voice transcript suppressed: player={}, transcript={}", player.getName().getString(), input.transcript());
        }
        return duplicate;
    }

    private static boolean shouldDropRawAudio(ServerPlayerEntity player, byte[] audioBytes, VoiceRuntimeConfig config) {
        if (player == null || audioBytes == null || audioBytes.length == 0) {
            return true;
        }
        double rmsDb = VoiceNoiseFilter.computeRmsDb(audioBytes);
        MicrophoneSensitivityGate gate = microphoneGate(player.getUuid(), config);
        if (VoiceNoiseFilter.isSilent(audioBytes, config)) {
            if (Double.isFinite(rmsDb)) {
                gate.updateBackgroundLevel(rmsDb);
            }
            return true;
        }
        if (Double.isFinite(rmsDb) && !gate.isSignificantInput(rmsDb)) {
            gate.updateBackgroundLevel(rmsDb);
            return true;
        }
        return false;
    }

    private static MicrophoneSensitivityGate microphoneGate(java.util.UUID playerUuid, VoiceRuntimeConfig config) {
        return MICROPHONE_GATES.computeIfAbsent(
            playerUuid,
            ignored -> new MicrophoneSensitivityGate(config == null ? VoiceRuntimeConfig.load().micSensitivityDb() : config.micSensitivityDb())
        );
    }

    private static void recordSttFailure(ServerPlayerEntity player, SttFailureHandler.SttFailureReason reason) {
        if (player == null) {
            return;
        }
        String status = sttFailureHandler(player).handleFailure(reason);
        VoiceRuntimeDiagnostics.INSTANCE.recordError("stt", status);
    }

    private static SttFailureHandler sttFailureHandler(ServerPlayerEntity player) {
        return STT_FAILURE_HANDLERS.computeIfAbsent(player.getUuid(), ignored -> new SttFailureHandler());
    }

}
