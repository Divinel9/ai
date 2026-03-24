package dev.aicompanion.mod.task.estimation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;

public final class TaskTimeEstimatorV2 {
    public static final float TIME_ESTIMATE_CONFIDENCE_MIN = 0.5f;
    private static final int DEFAULT_ESTIMATE = 200;

    public int estimateTicks(CompanionTask task, CompanionEntity companion) {
        if (task == null || companion == null) {
            return DEFAULT_ESTIMATE;
        }
        if (companion.getTaskQueue() == null) {
            return DEFAULT_ESTIMATE;
        }
        return estimateTicks(task, companion.getTaskQueue());
    }

    static int estimateTicks(CompanionTask task, CompanionTaskQueue queue) {
        if (task == null || queue == null) {
            return DEFAULT_ESTIMATE;
        }
        return (int) queue.computeAverageCompletionTicks(task.actionId()).orElse(DEFAULT_ESTIMATE);
    }
}
