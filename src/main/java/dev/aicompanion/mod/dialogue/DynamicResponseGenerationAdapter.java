package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.voice.VoiceRuntimeDiagnostics;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.server.network.ServerPlayerEntity;

public final class DynamicResponseGenerationAdapter implements ResponseGenerationAdapter {
    private static final String CANCEL_TASK_REPLY = "지금 맡은 작업은 정리할게.";
    private static final String RESUME_TASK_REPLY = "작업을 다시 이어서 진행할게.";
    private static final String PAUSE_TASK_REPLY = "지금 하던 일은 잠깐 멈춰둘게.";
    private static final String STANDBY_REPLY = "지금은 조용히 대기 상태로 들어갈게. 다시 부르면 바로 움직일게.";
    private static final String VOICE_AND_SUBTITLE_REPLY = "음성과 자막으로 같이 반응할게.";
    private static final String VOICE_ONLY_REPLY = "이제 음성으로만 반응할게.";
    private static final String SUBTITLE_ONLY_REPLY = "이제 자막 위주로 반응할게.";
    private static final String TRADE_PREFIX = " 근처 주민 거래는 ";
    private static final String TASK_QUEUE_STANDBY_EMPTY = "지금은 스탠바이 상태라서, 새 지시를 기다리고 있어.";
    private static final String TASK_QUEUE_PAUSED_EMPTY = "지금 작업은 멈춰 둔 상태고, 따로 잡힌 다음 일은 없어.";
    private static final String TASK_QUEUE_EMPTY = "지금 잡힌 작업은 없어.";
    private static final String TASK_QUEUE_PAUSED = "지금 작업은 잠시 멈춘 상태야.";
    private static final String TASK_QUEUE_RUNNING = "지금은 이 순서대로 움직이고 있어.";
    private static final String TASK_QUEUE_STANDBY = "지금은 스탠바이 상태로 대기 중이야.";
    private static final String TASK_HEAD_PREFIX = " 첫 번째는 ";
    private static final String TASK_HEAD_SUFFIX = "야.";
    private static final String TASK_TAIL_PREFIX = " 그다음은 ";
    private static final String TASK_TAIL_SUFFIX = " 순서야.";
    private static final String DIAGNOSTICS_PREFIX = "현재 진단은 interpreter=";

    @Override
    public String generateReply(CompanionEntity companion, ServerPlayerEntity player, DialogueIntent intent) {
        String generated = intent.generatedReply()
            .map(String::trim)
            .filter(reply -> !reply.isBlank())
            .orElse("");
        if (!generated.isBlank()) {
            return generated;
        }
        if (intent.intentFamily().filter("system_voice_task_control"::equals).isPresent()) {
            String subaction = intent.subaction().orElse("");
            if ("show_task_queue".equals(subaction)) {
                return formatTaskQueueReply(companion);
            }
            if ("cancel_task".equals(subaction)) {
                return CANCEL_TASK_REPLY;
            }
            if ("pause_resume".equals(subaction)) {
                boolean enabled = intent.slots().has("enabled") && intent.slots().get("enabled").getAsBoolean();
                return enabled ? RESUME_TASK_REPLY : PAUSE_TASK_REPLY;
            }
            if ("diagnostics".equals(subaction)) {
                return formatDiagnosticsReply(companion);
            }
            if ("despawn_or_standby".equals(subaction)) {
                return STANDBY_REPLY;
            }
            if ("voice_policy".equals(subaction)) {
                boolean voiceEnabled = intent.slots().has("voice_enabled") && intent.slots().get("voice_enabled").getAsBoolean();
                boolean subtitleEnabled = !intent.slots().has("subtitle_enabled") || intent.slots().get("subtitle_enabled").getAsBoolean();
                if (voiceEnabled && subtitleEnabled) {
                    return VOICE_AND_SUBTITLE_REPLY;
                }
                if (voiceEnabled) {
                    return VOICE_ONLY_REPLY;
                }
                return SUBTITLE_ONLY_REPLY;
            }
        }
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()) {
            String subaction = intent.subaction().orElse("");
            if ("status_report".equals(subaction)) {
                String status = CompanionStatusFormatter.formatStatus(
                    companion.getBehaviorSettings(),
                    companion.getPerceptionSnapshot(),
                    companion.getMemorySystem()
                );
                String verifiedResult = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                    .map(DynamicResponseGenerationAdapter::formatVerifiedRuntimeResult)
                    .orElse("");
                String rankedTrade = companion.getMemorySystem().summarizeRankedTradeObservations(1).stream()
                    .findFirst()
                    .map(summary -> TRADE_PREFIX + summary.replace("Ranked nearby merchant offers: ", "") + ".")
                    .orElse("");
                return String.join(" ", List.of(status, verifiedResult, rankedTrade).stream()
                    .filter(part -> part != null && !part.isBlank())
                    .toList());
            }
            if ("inventory_report".equals(subaction)) {
                return CompanionStatusFormatter.formatInventory(
                    companion.getBehaviorSettings(),
                    companion.getMainHandStack(),
                    companion.getOffHandStack(),
                    List.of(
                        companion.getEquippedStack(EquipmentSlot.HEAD),
                        companion.getEquippedStack(EquipmentSlot.CHEST),
                        companion.getEquippedStack(EquipmentSlot.LEGS),
                        companion.getEquippedStack(EquipmentSlot.FEET)
                    )
                );
            }
        }
        return "";
    }

    private String formatTaskQueueReply(CompanionEntity companion) {
        List<CompanionTask> tasks = companion.getTaskQueue().snapshot();
        if (tasks.isEmpty()) {
            if (companion.getBehaviorSettings().isStandbyMode()) {
                return TASK_QUEUE_STANDBY_EMPTY;
            }
            return companion.getTaskQueue().isPaused() ? TASK_QUEUE_PAUSED_EMPTY : TASK_QUEUE_EMPTY;
        }

        String queueState = companion.getTaskQueue().isPaused() ? TASK_QUEUE_PAUSED : TASK_QUEUE_RUNNING;
        if (companion.getBehaviorSettings().isStandbyMode()) {
            queueState = TASK_QUEUE_STANDBY;
        }
        CompanionTask head = tasks.get(0);
        String tail = tasks.stream()
            .skip(1)
            .limit(2)
            .map(this::describeTask)
            .collect(Collectors.joining(" -> "));
        StringBuilder reply = new StringBuilder(queueState)
            .append(TASK_HEAD_PREFIX)
            .append(describeTask(head))
            .append(TASK_HEAD_SUFFIX);
        if (!tail.isBlank()) {
            reply.append(TASK_TAIL_PREFIX).append(tail).append(TASK_TAIL_SUFFIX);
        }
        companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
            .map(DynamicResponseGenerationAdapter::formatVerifiedRuntimeResult)
            .filter(result -> !result.isBlank())
            .ifPresent(result -> reply.append(" ").append(result));
        return reply.toString();
    }

    private String formatDiagnosticsReply(CompanionEntity companion) {
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        VoiceRuntimeDiagnostics voiceDiagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        String queueState = companion.getTaskQueue().isPaused() ? "paused" : "running";
        int queueSize = companion.getTaskQueue().snapshot().size();
        String decision = companion.getBehaviorSettings().getLastAutonomousDecision().isBlank()
            ? "none"
            : companion.getBehaviorSettings().getLastAutonomousDecision();
        return formatDiagnosticsSummary(
            diagnostics.lastInterpreterUsed(),
            diagnostics.lastFallbackReason(),
            diagnostics.lastParsedIntent(),
            queueState,
            queueSize,
            decision,
            companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                .map(DynamicResponseGenerationAdapter::formatDiagnosticsRuntimeResult)
                .orElse("none"),
            diagnostics.lastImmediateAckLatencyMillis(),
            diagnostics.lastModelLatencyMillis(),
            diagnostics.lastEndToEndLatencyMillis(),
            diagnostics.lastProcessingOverheadMillis(),
            diagnostics.inFlightRejectCount(),
            voiceDiagnostics.lastAudioAckLatencyMillis(),
            voiceDiagnostics.lastSttLatencyMillis(),
            voiceDiagnostics.lastRouteLatencyMillis(),
            voiceDiagnostics.lastTtsLatencyMillis(),
            voiceDiagnostics.lastVoiceEndToEndMillis(),
            voiceDiagnostics.duplicateTranscriptSuppressions(),
            companion.getBehaviorSettings().getLastDangerScore()
        );
    }

    static String formatDiagnosticsSummary(
        String interpreter,
        String fallback,
        String lastIntent,
        String queueState,
        int queueSize,
        String decision,
        String runtimeResult,
        long ackMs,
        long modelMs,
        long totalMs,
        long overheadMs,
        long inFlightRejects,
        long voiceAckMs,
        long sttMs,
        long routeMs,
        long ttsMs,
        long voiceTotalMs,
        long duplicateTranscripts,
        double danger
    ) {
        return DIAGNOSTICS_PREFIX + interpreter
            + ", fallback=" + fallback
            + ", last_intent=" + lastIntent
            + ", queue=" + queueState + "/" + queueSize
            + ", decision=" + decision
            + ", runtime=" + runtimeResult
            + ", ack_ms=" + ackMs
            + ", model_ms=" + modelMs
            + ", total_ms=" + totalMs
            + ", overhead_ms=" + overheadMs
            + ", inflight_rejects=" + inFlightRejects
            + ", voice_ack_ms=" + voiceAckMs
            + ", stt_ms=" + sttMs
            + ", route_ms=" + routeMs
            + ", tts_ms=" + ttsMs
            + ", voice_total_ms=" + voiceTotalMs
            + ", dup_transcripts=" + duplicateTranscripts
            + ", danger=" + String.format(Locale.ROOT, "%.1f", danger)
            + ".";
    }

    static String formatVerifiedRuntimeResult(RuntimeTaskResult result) {
        if (result == null || result.detail().isBlank()) {
            return "";
        }
        String recency = result.recordedAtTick() >= 0 ? " tick=" + result.recordedAtTick() : "";
        return result.success()
            ? "방금 검증한 " + result.actionLabel() + " " + result.outcomeKind() + recency + " 결과는 " + result.detail() + "."
            : "최근 검증한 " + result.actionLabel() + " " + result.outcomeKind() + recency + " 실패는 " + result.detail() + ".";
    }

    static String formatDiagnosticsRuntimeResult(RuntimeTaskResult result) {
        if (result == null) {
            return "none";
        }
        String tick = result.recordedAtTick() >= 0 ? Long.toString(result.recordedAtTick()) : "na";
        String detail = sanitizeDiagnosticsValue(result.detail());
        return result.actionId().toLowerCase(Locale.ROOT)
            + ":" + sanitizeDiagnosticsValue(result.outcomeKind())
            + ":tick=" + tick
            + ":detail=" + detail;
    }

    private static String sanitizeDiagnosticsValue(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace(',', ';')
            .trim();
    }

    private String describeTask(CompanionTask task) {
        return switch (task.actionId()) {
            case "FOLLOW_PLAYER" -> isKeepDistanceTask(task) ? "거리를 두고 따라가기" : "따라가기";
            case "GUARD_AREA" -> "주변 경계 지키기";
            case "PATROL_AREA" -> "주변 순찰";
            case "LEAD_WAY" -> "앞장서 안내";
            case "WAIT" -> "대기";
            case "EXPLORE_AREA" -> "주변 탐색";
            case "GATHER_RESOURCE" -> "자원 수집";
            case "BUILD_STRUCTURE" -> "구조물 짓기";
            case "DIG_TERRAIN" -> "지형 파기";
            case "COMBAT_SUPPORT" -> "전투 지원";
            case "DELIVER_ITEMS_TO_PLAYER" -> "아이템 전달";
            case "STORE_ITEMS_IN_CONTAINER" -> "보관함 저장";
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> "보관함 회수";
            case "CRAFT_RECIPE" -> "제작";
            case "SMELT_ITEMS" -> "제련";
            case "PREPARE_FARMLAND" -> "밭 준비";
            case "RING_BELL" -> "종 울리기";
            case "PLAY_JUKEBOX" -> "주크박스 재생";
            case "PLANT_CROPS" -> "작물 심기";
            case "HARVEST_RIPE_CROPS" -> "작물 수확";
            default -> task.actionId().toLowerCase(Locale.ROOT);
        };
    }

    private boolean isKeepDistanceTask(CompanionTask task) {
        String distancePolicy = task.params().has("distance_policy")
            ? task.params().get("distance_policy").getAsString()
            : "";
        return "far".equalsIgnoreCase(distancePolicy)
            || "wide".equalsIgnoreCase(distancePolicy)
            || task.params().has("distance_blocks");
    }
}
