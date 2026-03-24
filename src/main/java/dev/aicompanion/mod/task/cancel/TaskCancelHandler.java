package dev.aicompanion.mod.task.cancel;

public final class TaskCancelHandler {
    public record CancelResult(String taskId, int progress, String reason) {
        public CancelResult {
            taskId = taskId == null ? "" : taskId;
            progress = Math.max(0, progress);
            reason = reason == null ? "" : reason;
        }
    }

    public CancelResult cancel(String taskId, int currentProgress, String reason) {
        return new CancelResult(taskId, currentProgress, reason);
    }

    public CancelResult cancel(dev.aicompanion.mod.task.CompanionTask task, int currentProgress, String reason) {
        if (task == null) {
            return new CancelResult("", currentProgress, reason);
        }
        if (currentProgress > 0) {
            task.setResultSummary("task:partial:action=" + task.actionId() + ":progress=" + Math.max(0, currentProgress));
        }
        return new CancelResult(task.actionId(), currentProgress, reason);
    }

    public String emitCode(CancelResult result) {
        if (result == null) {
            return "task:cancelled:name=none:progress=0";
        }
        return "task:cancelled:name="
            + (result.taskId().isBlank() ? "task" : result.taskId())
            + ":progress=" + result.progress()
            + ":reason=" + (result.reason().isBlank() ? "none" : result.reason().replace(' ', '_'));
    }
}
