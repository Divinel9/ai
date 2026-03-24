package dev.aicompanion.mod.task;

public final class TaskProgressVisualizer {
    public ProgressView describe(CompanionTask task, CompanionTaskQueue queue, long currentTick) {
        long estimate = new TaskTimeEstimator().estimateTicks(task, queue);
        long remaining = new TaskTimeEstimator().estimateRemainingTicks(task, queue, currentTick);
        int percent = estimate <= 0L ? 0 : TaskRound2Support.clampPercent((int) Math.round((Math.max(0L, estimate - remaining) * 100.0D) / estimate));
        return new ProgressView(TaskRound2Support.percentBar(percent), percent, remaining);
    }

    public record ProgressView(String bar, int percent, long remainingTicks) {
        public String statusCode() {
            return "task:progress_visual:bar=" + this.bar.replace('#', 'x') + ":percent=" + this.percent + ":remaining=" + this.remainingTicks;
        }
    }
}
