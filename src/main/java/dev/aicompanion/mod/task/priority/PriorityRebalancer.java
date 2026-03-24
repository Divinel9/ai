package dev.aicompanion.mod.task.priority;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PriorityRebalancer {
    public static final int REBALANCE_INTERVAL_TICKS = 200;
    private static final double AGING_BONUS_PER_100_TICKS = 0.05D;
    private static final double FAILURE_PENALTY = 0.2D;

    public void rebalance(CompanionTaskQueue queue, CompanionEntity companion) {
        if (queue == null) {
            return;
        }
        List<CompanionTask> reordered = new ArrayList<>();
        for (CompanionTask task : queue.snapshot()) {
            CompanionTask copy = CompanionTask.fromNbt(task.toNbt());
            if (shouldRaisePriority(copy)) {
                copy.setPriority(TaskPriority.CRITICAL);
            } else {
                copy.setPriority(adjustPriority(copy, companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime()));
            }
            reordered.add(copy);
        }
        reordered.sort(Comparator.comparingInt(task -> task.priority().level()));
        queue.replaceWith(reordered, companion == null ? 0L : companion.getWorld().getTime(), "rebalance");
    }

    static boolean shouldRaisePriority(CompanionTask task) {
        if (task == null) {
            return false;
        }
        String action = task.actionId().toLowerCase();
        String goal = task.goal().toLowerCase();
        return action.contains("combat") || goal.contains("combat") || action.contains("escape") || goal.contains("danger");
    }

    private TaskPriority adjustPriority(CompanionTask task, long currentTick) {
        long waited = Math.max(0L, currentTick - task.createdAt());
        double agingBonus = (waited / 100.0D) * AGING_BONUS_PER_100_TICKS;
        double failurePenalty = task.retryCount() > 0 ? FAILURE_PENALTY : 0.0D;
        double score = agingBonus - failurePenalty;
        if (score >= 0.6D) {
            return TaskPriority.HIGH;
        }
        if (score >= 0.2D) {
            return TaskPriority.NORMAL;
        }
        return task.priority();
    }
}
