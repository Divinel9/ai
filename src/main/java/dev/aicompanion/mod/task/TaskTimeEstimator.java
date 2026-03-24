package dev.aicompanion.mod.task;

import java.util.Map;
import java.util.OptionalLong;

public final class TaskTimeEstimator {
    private static final Map<String, Long> DEFAULT_TICKS = Map.of(
        "combat", 200L,
        "gather", 320L,
        "build", 480L,
        "farm", 260L,
        "explore", 360L,
        "utility", 180L,
        "general", 240L
    );

    public long estimateTicks(CompanionTask task, CompanionTaskQueue queue) {
        if (task == null) {
            return 0L;
        }
        if (queue != null) {
            OptionalLong average = queue.computeAverageCompletionTicks(task.actionId());
            if (average.isPresent()) {
                return Math.max(20L, average.getAsLong());
            }
        }
        long base = DEFAULT_TICKS.getOrDefault(TaskSurfaceSupport.domain(task), DEFAULT_TICKS.get("general"));
        return base + Math.max(0, TaskSurfaceSupport.requestedAmount(task) - 1) * 40L;
    }

    public long estimateRemainingTicks(CompanionTask task, CompanionTaskQueue queue, long currentTick) {
        if (task == null) {
            return 0L;
        }
        long estimate = estimateTicks(task, queue);
        long elapsed = Math.max(0L, currentTick - task.createdAt());
        return Math.max(0L, estimate - elapsed);
    }

    public String statusCode(CompanionTask task, CompanionTaskQueue queue, long currentTick) {
        return "task:time_estimator:task=" + TaskSurfaceSupport.compactTaskLabel(task)
            + ":estimate=" + estimateTicks(task, queue)
            + ":remaining=" + estimateRemainingTicks(task, queue, currentTick);
    }
}
