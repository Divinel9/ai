package dev.aicompanion.mod.command;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.CompanionLocator;
import dev.aicompanion.mod.dialogue.CompanionStatusFormatter;
import dev.aicompanion.mod.dialogue.LlmRuntimeDiagnostics;
import dev.aicompanion.mod.dialogue.OpenAiRuntimeConfig;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.summon.CompanionSummoner;
import dev.aicompanion.mod.voice.SpeechInput;
import dev.aicompanion.mod.voice.VoiceRuntimeDiagnostics;
import java.util.Locale;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class CompanionDebugCommands {
    private CompanionDebugCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("aicompanion")
            .then(literal("summon")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> summon(context.getSource())))
            .then(literal("verify_summon")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> verifySummon(context.getSource())))
            .then(literal("status")
                .executes(context -> status(context.getSource())))
            .then(literal("debug")
                .then(literal("llm")
                    .executes(context -> debugLlm(context.getSource())))
                .then(literal("voice_text")
                    .then(argument("message", StringArgumentType.greedyString())
                        .executes(context -> debugVoiceText(
                            context.getSource(),
                            StringArgumentType.getString(context, "message")
                        ))))));
    }

    private static int summon(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        BlockPos pos = player.getBlockPos();
        CompanionEntity companion = CompanionSummoner.spawn(player.getServerWorld(), player, pos);
        if (companion == null) {
            source.sendError(Text.literal("Companion summon failed."));
            return 0;
        }

        source.sendFeedback(() -> Text.literal("AI companion summoned at " + pos.toShortString()), false);
        return 1;
    }

    private static int verifySummon(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        BlockPos pos = player.getBlockPos();
        CompanionEntity companion = CompanionSummoner.spawn(player.getServerWorld(), player, pos);
        if (companion == null) {
            source.sendError(Text.literal("Companion summon verification failed."));
            return 0;
        }

        boolean ownerMatches = player.getUuid().equals(companion.getOwnerUuid());
        boolean presentInWorld = player.getServerWorld().getEntity(companion.getUuid()) == companion;
        boolean persistent = companion.cannotDespawn() && companion.isPersistent();
        boolean firstContactReady = companion.isInFirstContactSequence();

        if (!(ownerMatches && presentInWorld && persistent && firstContactReady)) {
            source.sendError(Text.literal(
                "Verification failed: owner=" + ownerMatches
                    + ", world=" + presentInWorld
                    + ", persistent=" + persistent
                    + ", firstContact=" + firstContactReady
            ));
            return 0;
        }

        source.sendFeedback(() -> Text.literal(
            "Verification passed: companion spawned at " + companion.getBlockPos().toShortString()
        ), false);
        return 1;
    }

    private static int status(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        CompanionEntity companion = CompanionLocator.findOwnedCompanion(player);
        if (companion == null) {
            source.sendFeedback(() -> Text.literal("No owned companion is active."), false);
            return 0;
        }

        source.sendFeedback(() -> Text.literal(
            "Companion status: " + companion.getDisplayName().getString()
                + " pos=" + companion.getBlockPos().toShortString()
                + " directive=" + companion.getBehaviorSettings().getCurrentDirective().name()
                + " gather=" + blankToDash(companion.getBehaviorSettings().getRequestedResource())
                + " build=" + blankToDash(companion.getBehaviorSettings().getRequestedBuild())
        ), false);
        source.sendFeedback(() -> Text.literal(
            "planner="
                + blankToDash(companion.getBehaviorSettings().getLastAutonomousDecision())
                + " score=" + String.format(Locale.ROOT, "%.2f", companion.getBehaviorSettings().getLastAutonomousDecisionScore())
                + " danger=" + String.format(Locale.ROOT, "%.2f", companion.getBehaviorSettings().getLastDangerScore())
                + " inventory=" + blankToDash(companion.getBehaviorSettings().getLastInventorySummary())
        ), false);
        source.sendFeedback(() -> Text.literal(
            "reason=" + blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionReason())
        ), false);
        source.sendFeedback(() -> Text.literal(
            "comparison=" + blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionComparison())
        ), false);
        source.sendFeedback(() -> Text.literal(
            "candidates=" + blankToDash(companion.getBehaviorSettings().getLastAutonomousCandidateSummary())
        ), false);
        source.sendFeedback(() -> Text.literal(
            "focus="
                + blankToDash(CompanionStatusFormatter.formatAutonomyFocus(
                    companion.getBehaviorSettings(),
                    companion.getMemorySystem()
                ))
        ), false);
        source.sendFeedback(() -> Text.literal(
            "decision_history=" + blankToDash(CompanionStatusFormatter.formatDecisionHistory(companion.getBehaviorSettings().getDecisionHistory()))
        ), false);
        source.sendFeedback(() -> Text.literal(
            "planner_trend=" + blankToDash(companion.getMemorySystem().summarizePlannerTrend(5))
                + " stability=" + blankToDash(companion.getMemorySystem().summarizePlannerStability(5))
        ), false);
        source.sendFeedback(() -> Text.literal(
            "explore_trend=" + blankToDash(companion.getMemorySystem().summarizeExplorationTargetTrend(3))
                + " gather_trend=" + blankToDash(companion.getMemorySystem().summarizeGatherResourceTrend(3))
                + " farm_trend=" + blankToDash(companion.getMemorySystem().summarizeFarmingTargetTrend(3))
        ), false);

        // V2 AutonomyLoop 상태
        try {
            var brain = companion.getBrainV2();
            if (brain != null && brain.autonomyLoop() != null) {
                var loop = brain.autonomyLoop();
                source.sendFeedback(() -> Text.literal(
                    "§6[V2 AutonomyLoop]§r " + loop.statusSummary()
                ), false);
                var goal = loop.deliberator().currentGoal();
                source.sendFeedback(() -> Text.literal(
                    "§6[V2 Goal]§r " + (goal != null ? goal.toString() : "NONE")
                ), false);
                source.sendFeedback(() -> Text.literal(
                    "§6[V2 Critic]§r " + loop.critic().statusSummary()
                ), false);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDebugCommands] Swallowed exception", ignored);
        }

        return 1;
    }

    private static int debugLlm(ServerCommandSource source) {
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        VoiceRuntimeDiagnostics voiceDiagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();
        diagnostics.recordApiKeyVisibility(config.apiKey().isPresent(), config.apiKeySource());

        source.sendFeedback(() -> Text.literal("api key visible: " + yesNo(diagnostics.isApiKeyVisible()) + " (" + diagnostics.apiKeySource() + ")"), false);
        source.sendFeedback(() -> Text.literal("last interpreter used: " + diagnostics.lastInterpreterUsed()), false);
        source.sendFeedback(() -> Text.literal("last fallback reason: " + diagnostics.lastFallbackReason()), false);
        source.sendFeedback(() -> Text.literal("last parsed intent: " + diagnostics.lastParsedIntent()), false);
        source.sendFeedback(() -> Text.literal("last request timestamp: " + diagnostics.lastRequestStartedText()), false);
        source.sendFeedback(() -> Text.literal("last response timestamp: " + diagnostics.lastResponseReceivedText()), false);
        source.sendFeedback(() -> Text.literal("last async dispatch: " + diagnostics.lastAsyncDispatchText()), false);
        source.sendFeedback(() -> Text.literal("last immediate ack: " + diagnostics.lastImmediateAckText()), false);
        source.sendFeedback(() -> Text.literal("last in-flight reject: " + diagnostics.lastInFlightRejectedText()), false);
        source.sendFeedback(() -> Text.literal("last async completion: " + diagnostics.lastAsyncCompletionText()), false);
        source.sendFeedback(() -> Text.literal(
            "latency ack_ms=" + diagnostics.lastImmediateAckLatencyMillis()
                + " model_ms=" + diagnostics.lastModelLatencyMillis()
                + " total_ms=" + diagnostics.lastEndToEndLatencyMillis()
                + " overhead_ms=" + diagnostics.lastProcessingOverheadMillis()
                + " inflight_rejects=" + diagnostics.inFlightRejectCount()
        ), false);
        source.sendFeedback(() -> Text.literal("voice last_audio=" + voiceDiagnostics.lastAudioReceivedText()), false);
        source.sendFeedback(() -> Text.literal("voice last_ack=" + voiceDiagnostics.lastAudioAcknowledgedText()), false);
        source.sendFeedback(() -> Text.literal("voice last_stt=" + voiceDiagnostics.lastSttCompletedText()), false);
        source.sendFeedback(() -> Text.literal("voice last_routed=" + voiceDiagnostics.lastTranscriptRoutedText()), false);
        source.sendFeedback(() -> Text.literal("voice last_suppressed=" + voiceDiagnostics.lastTranscriptSuppressedText()), false);
        source.sendFeedback(() -> Text.literal("voice last_tts_queued=" + voiceDiagnostics.lastTtsQueuedText()), false);
        source.sendFeedback(() -> Text.literal("voice last_tts_done=" + voiceDiagnostics.lastTtsCompletedText()), false);
        source.sendFeedback(() -> Text.literal(
            "voice latency ack_ms=" + voiceDiagnostics.lastAudioAckLatencyMillis()
                + " stt_ms=" + voiceDiagnostics.lastSttLatencyMillis()
                + " route_ms=" + voiceDiagnostics.lastRouteLatencyMillis()
                + " tts_ms=" + voiceDiagnostics.lastTtsLatencyMillis()
                + " voice_total_ms=" + voiceDiagnostics.lastVoiceEndToEndMillis()
                + " dup_transcripts=" + voiceDiagnostics.duplicateTranscriptSuppressions()
        ), false);
        return 1;
    }

    private static int debugVoiceText(ServerCommandSource source, String message) {
        ServerPlayerEntity player = source.getPlayer();
        boolean routed = AiCompanionMod.VOICE_SYSTEM.acceptTranscript(player, new SpeechInput(message, "ko-KR", 1.0D));
        if (!routed) {
            source.sendError(Text.literal("Voice transcript was rejected or no companion was available."));
            return 0;
        }

        source.sendFeedback(() -> Text.literal("Voice transcript routed into the dialogue runtime."), false);
        return 1;
    }

    private static String yesNo(boolean value) {
        return value ? "yes" : "no";
    }

    private static String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}