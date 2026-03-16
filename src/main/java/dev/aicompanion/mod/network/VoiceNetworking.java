package dev.aicompanion.mod.network;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.voice.SpeechInput;
import dev.aicompanion.mod.voice.VoiceRuntimeConfig;
import dev.aicompanion.mod.voice.VoiceRuntimeDiagnostics;
import dev.aicompanion.mod.voice.VoiceTranscriptDeduplicator;
import dev.aicompanion.mod.voice.VoiceTranscriptSanitizer;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class VoiceNetworking {
    private static final ExecutorService VOICE_IO_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-voice-io");
        thread.setDaemon(true);
        return thread;
    });
    private static final VoiceTranscriptDeduplicator TRANSCRIPT_DEDUPLICATOR = new VoiceTranscriptDeduplicator();
    private static final String TRANSCRIPT_ROUTE_FAILED = "음성 입력을 동료에게 전달하지 못했어. 동료를 먼저 소환해줘.";
    private static final String TRANSCRIPT_ROUTED_PREFIX = "음성 입력 전달됨: ";
    private static final String AUDIO_RECEIVED = "음성 입력 받았어. 바로 들어볼게.";
    private static final String STT_API_KEY_MISSING = "STT를 쓰려면 OpenAI API 키가 게임 환경에서 보여야 해.";
    private static final String STT_FAILED = "음성을 이해하지 못했어. 다시 조금 더 또렷하게 말해줘.";
    private static final String STT_RESULT_PREFIX = "음성 전사: ";
    private static final String AUDIO_ROUTE_FAILED = "음성 전사를 동료에게 전달하지 못했어. 동료를 먼저 소환해줘.";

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
    }

    private static void handleTranscript(ServerPlayerEntity player, VoiceTranscriptC2SPayload payload) {
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(new SpeechInput(payload.transcript(), payload.locale(), 1.0D));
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

        long startedAt = System.currentTimeMillis();
        VoiceRuntimeDiagnostics.INSTANCE.recordAudioReceived(startedAt);
        VoiceRuntimeDiagnostics.INSTANCE.recordAudioAcknowledged(startedAt);

        CompletableFuture
            .supplyAsync(() -> AiCompanionMod.VOICE_SYSTEM.speechToText().transcribe(payload.audioBytes()), VOICE_IO_EXECUTOR)
            .thenApply(result -> {
                VoiceRuntimeDiagnostics.INSTANCE.recordSttCompleted(startedAt);
                return result.flatMap(VoiceTranscriptSanitizer::sanitize);
            })
            .exceptionally(throwable -> {
                VoiceRuntimeDiagnostics.INSTANCE.recordSttCompleted(startedAt);
                AiCompanionMod.LOGGER.warn("Voice transcription task failed.", throwable);
                return Optional.empty();
            })
            .thenAccept(result -> player.getServer().execute(() -> finishAudioHandling(player, result)));
    }

    private static void finishAudioHandling(ServerPlayerEntity player, Optional<SpeechInput> result) {
        if (result.isEmpty()) {
            player.sendMessage(Text.literal(STT_FAILED), false);
            return;
        }
        if (isDuplicateTranscript(player, result.get())) {
            return;
        }

        boolean routed = AiCompanionMod.VOICE_SYSTEM.acceptTranscript(player, result.get());
        if (!routed) {
            player.sendMessage(Text.literal(AUDIO_ROUTE_FAILED), false);
            return;
        }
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
        boolean duplicate = TRANSCRIPT_DEDUPLICATOR.shouldSuppress(player.getUuid(), input, System.currentTimeMillis());
        if (duplicate) {
            VoiceRuntimeDiagnostics.INSTANCE.recordTranscriptSuppressed();
            AiCompanionMod.LOGGER.info("Duplicate voice transcript suppressed: player={}, transcript={}", player.getName().getString(), input.transcript());
        }
        return duplicate;
    }

}