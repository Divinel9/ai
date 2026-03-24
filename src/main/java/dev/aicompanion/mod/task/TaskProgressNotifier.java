package dev.aicompanion.mod.task;

public final class TaskProgressNotifier {
    private final TaskTimeEstimator timeEstimator = new TaskTimeEstimator();

    public ProgressUpdate describe(CompanionTask task, CompanionTaskQueue queue, long currentTick) {
        if (task == null) {
            return new ProgressUpdate("", 0, 0L, "task:progress:none", "no_task");
        }
        long estimate = Math.max(1L, this.timeEstimator.estimateTicks(task, queue));
        long elapsed = Math.max(0L, currentTick - task.createdAt());
        int percent = (int) Math.max(0L, Math.min(100L, Math.round((elapsed * 100.0D) / estimate)));
        long remaining = Math.max(0L, estimate - elapsed);
        String code = "task:progress:task=" + TaskSurfaceSupport.compactTaskLabel(task) + ":percent=" + percent + ":remaining=" + remaining;
        String message = task.status().name().toLowerCase(java.util.Locale.ROOT) + ":" + percent + "%";
        return new ProgressUpdate(task.id(), percent, remaining, code, message);
    }

    public record ProgressUpdate(String taskId, int percent, long remainingTicks, String statusCode, String message) {
        public ProgressUpdate {
            taskId = taskId == null ? "" : taskId;
            percent = Math.max(0, Math.min(100, percent));
            remainingTicks = Math.max(0L, remainingTicks);
            statusCode = statusCode == null ? "" : statusCode;
            message = message == null ? "" : message;
        }
    }
}
