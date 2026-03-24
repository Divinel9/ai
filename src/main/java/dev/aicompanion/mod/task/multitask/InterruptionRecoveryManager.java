package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;

public final class InterruptionRecoveryManager {
    public static final int RECOVERY_MAX_RETRIES = 3;

    public RecoveryPlan planRecovery(CompanionTask interruptedTask, String interruptionReason) {
        String taskId = interruptedTask == null ? "" : interruptedTask.id();
        String actionId = interruptedTask == null ? "unknown" : interruptedTask.actionId();
        String reason = interruptionReason == null || interruptionReason.isBlank() ? "unknown" : interruptionReason;
        return new RecoveryPlan(taskId, actionId, reason, RECOVERY_MAX_RETRIES, "task:recovery:action=" + actionId + ":reason=" + reason);
    }

    public record RecoveryPlan(String taskId, String actionId, String reason, int maxRetries, String statusCode) {}
}
