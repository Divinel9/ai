package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.FailureReason;
import java.util.Map;

public final class FailureRootCauseAnalyzer {
    public static final int ANALYSIS_CONTEXT_KEYS = 10;

    public RootCause analyze(CompanionTask failedTask, FailureReason reason, Map<String, Object> context) {
        FailureReason safeReason = reason == null ? FailureReason.UNKNOWN : reason;
        Map<String, Object> safeContext = context == null ? Map.of() : context;

        if (safeReason == FailureReason.RESOURCE_MISSING || safeReason == FailureReason.INVENTORY_FULL) {
            return new RootCause(RootCause.Category.RESOURCE, evidence(failedTask, safeContext, "resource"), 85);
        }
        if (safeReason == FailureReason.PATH_BLOCKED || safeReason == FailureReason.BLOCKED || hasContextKey(safeContext, "location")) {
            return new RootCause(RootCause.Category.LOCATION, evidence(failedTask, safeContext, "location"), 78);
        }
        if (safeReason == FailureReason.TIMEOUT) {
            return new RootCause(RootCause.Category.TIME, evidence(failedTask, safeContext, "time"), 82);
        }
        if (safeReason == FailureReason.TOOL_BROKEN || safeReason == FailureReason.NO_TARGET) {
            return new RootCause(RootCause.Category.CAPABILITY, evidence(failedTask, safeContext, "capability"), 75);
        }
        if (safeReason == FailureReason.ENEMY_INTERRUPT || safeReason == FailureReason.DANGER_DETECTED) {
            return new RootCause(RootCause.Category.THREAT, evidence(failedTask, safeContext, "threat"), 88);
        }
        return new RootCause(RootCause.Category.UNKNOWN, evidence(failedTask, safeContext, "unknown"), 40);
    }

    private static boolean hasContextKey(Map<String, Object> context, String needle) {
        return context.keySet().stream().anyMatch(key -> key != null && key.toLowerCase(java.util.Locale.ROOT).contains(needle));
    }

    private static String evidence(CompanionTask task, Map<String, Object> context, String fallback) {
        if (context.containsKey("detail")) {
            return String.valueOf(context.get("detail"));
        }
        if (task != null && task.reason() != null && !task.reason().isBlank()) {
            return task.reason();
        }
        return fallback;
    }
}
