package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;

public final class TaskCancelHandler {
    public CancellationReport cancelAll(CompanionTaskQueue queue, long currentTick, String reason) {
        if (queue == null) {
            return new CancellationReport(0, false, "missing_queue");
        }
        int affected = queue.snapshot().size();
        queue.cancelAll(currentTick, reason);
        return new CancellationReport(affected, true, sanitize(reason));
    }

    public CancellationReport interruptForPlayerCommand(CompanionTaskQueue queue, long currentTick, String reason) {
        if (queue == null) {
            return new CancellationReport(0, false, "missing_queue");
        }
        int affected = queue.snapshot().size();
        queue.overrideForPlayerCommand(currentTick, reason);
        return new CancellationReport(affected, true, "player_command");
    }

    public boolean shouldCancelForDanger(CompanionTask task, CompanionPerceptionSnapshot perception) {
        if (task == null || perception == null || !perception.isCriticallyDangerous()) {
            return false;
        }
        return !"combat".equals(TaskSurfaceSupport.domain(task));
    }

    private String sanitize(String reason) {
        return reason == null || reason.isBlank() ? "cancelled" : reason.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    public record CancellationReport(int affectedTasks, boolean cancelled, String reason) {
        public CancellationReport {
            affectedTasks = Math.max(0, affectedTasks);
            reason = reason == null || reason.isBlank() ? "cancelled" : reason;
        }

        public String statusCode() {
            return "task:cancel:count=" + this.affectedTasks + ":cancelled=" + this.cancelled + ":reason=" + this.reason;
        }
    }
}
