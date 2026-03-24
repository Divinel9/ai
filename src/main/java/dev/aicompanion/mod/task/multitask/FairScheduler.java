package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class FairScheduler {
    public static final float FAIRNESS_WEIGHT = 0.5f;

    public CompanionTask selectFairNext(List<CompanionTask> tasks, Map<String, Long> executionHistory) {
        if (tasks == null || tasks.isEmpty()) {
            return null;
        }
        Map<String, Long> safeHistory = executionHistory == null ? Map.of() : executionHistory;
        return tasks.stream()
            .filter(task -> task != null)
            .min(Comparator
                .comparingLong((CompanionTask task) -> safeHistory.getOrDefault(task.id(), 0L))
                .thenComparingInt(task -> task.priority().level()))
            .orElse(null);
    }
}
