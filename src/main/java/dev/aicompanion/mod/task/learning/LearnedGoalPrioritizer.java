package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.task.goal.LongTermGoal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LearnedGoalPrioritizer {
    private final Map<String, int[]> goalOutcomes = new HashMap<>();

    public LongTermGoal choose(List<LongTermGoal> goals, TaskSuccessTracker tracker) {
        if (goals == null || goals.isEmpty()) {
            return null;
        }
        return goals.stream()
            .max(Comparator.comparingDouble(goal -> tracker == null ? 0.5D : tracker.getSuccessRate(goal.targetMetric())))
            .orElse(goals.getFirst());
    }

    public void recordGoalOutcome(String goalType, boolean achieved, long duration) {
        if (goalType == null || goalType.isBlank()) {
            return;
        }
        int[] stats = this.goalOutcomes.computeIfAbsent(goalType, ignored -> new int[3]);
        stats[0]++;
        if (achieved) {
            stats[1]++;
        }
        stats[2] += (int) Math.min(Integer.MAX_VALUE, Math.max(0L, duration));
    }

    public List<String> prioritize(List<String> goals) {
        if (goals == null || goals.isEmpty()) {
            return List.of();
        }
        return goals.stream()
            .sorted(Comparator.comparingDouble(this::goalScore).reversed())
            .toList();
    }

    public double getSuccessRate(String goalType) {
        int[] stats = this.goalOutcomes.get(goalType);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        return stats[1] / (double) stats[0];
    }

    private double goalScore(String goalType) {
        int[] stats = this.goalOutcomes.get(goalType);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        double successRate = stats[1] / (double) stats[0];
        double averageDuration = stats[2] / (double) stats[0];
        return successRate - Math.min(0.5D, averageDuration / 10000.0D);
    }
}
