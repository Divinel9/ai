package dev.aicompanion.mod.task;

import dev.aicompanion.mod.task.history.TaskHistory;

public final class TaskEfficiencyScorer {
    private final TaskTimeEstimator timeEstimator = new TaskTimeEstimator();

    public int score(CompanionTask task, TaskHistory history, CompanionTaskQueue queue) {
        if (task == null) {
            return 0;
        }
        long estimate = this.timeEstimator.estimateTicks(task, queue);
        double historyRate = history == null ? 0.5D : history.getSuccessRate();
        double speedScore = estimate <= 0L ? 0.0D : Math.max(0.0D, 1.0D - (estimate / 800.0D));
        double domainBonus = "combat".equals(TaskSurfaceSupport.domain(task)) ? 0.1D : 0.0D;
        return Math.max(0, Math.min(100, (int) Math.round((historyRate * 0.6D + speedScore * 0.3D + domainBonus) * 100.0D)));
    }

    public String statusCode(CompanionTask task, TaskHistory history, CompanionTaskQueue queue) {
        return "task:efficiency:task=" + TaskSurfaceSupport.compactTaskLabel(task) + ":score=" + score(task, history, queue);
    }
}
