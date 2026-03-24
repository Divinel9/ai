package dev.aicompanion.mod.task.optimization;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.evaluation.TaskScore;
import java.util.ArrayList;
import java.util.List;

public final class TaskRefactorer {
    public static final int REFACTOR_THRESHOLD = 40;
    private static final int FAILURE_STREAK_THRESHOLD = 3;

    public List<String> detectInefficiency(List<TaskScore> history) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        List<String> suggestions = new ArrayList<>();
        double average = getAverageScore(history);
        if (shouldRefactor(average)) {
            suggestions.add("task:refactor:average_low");
        }
        long failed = history.stream().filter(score -> !score.success()).count();
        if (failed >= FAILURE_STREAK_THRESHOLD) {
            suggestions.add("task:refactor:change_recommended");
        }
        return List.copyOf(suggestions);
    }

    public double getAverageScore(List<TaskScore> history) {
        if (history == null || history.isEmpty()) {
            return 0.0D;
        }
        return history.stream().mapToInt(TaskScore::score).average().orElse(0.0D);
    }

    public boolean shouldRefactor(double avgScore) {
        return avgScore < REFACTOR_THRESHOLD;
    }

    public List<CompanionTask> optimize(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        return tasks.stream()
            .filter(task -> task != null)
            .sorted(java.util.Comparator.comparing(CompanionTask::actionId).thenComparingLong(CompanionTask::createdAt))
            .toList();
    }
}
