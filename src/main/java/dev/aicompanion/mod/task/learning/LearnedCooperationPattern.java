package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class LearnedCooperationPattern {
    private final Map<String, Integer> attempts = new HashMap<>();
    private final Map<String, Integer> successes = new HashMap<>();

    public double efficiencyDelta(boolean withPlayer, double soloRate, double coopRate) {
        return withPlayer ? coopRate - soloRate : soloRate - coopRate;
    }

    public void recordCooperation(String taskType, boolean wasSuccessful) {
        String key = normalize(taskType);
        this.attempts.merge(key, 1, Integer::sum);
        if (wasSuccessful) {
            this.successes.merge(key, 1, Integer::sum);
        }
    }

    public double getCooperationRate(String taskType) {
        String key = normalize(taskType);
        int total = this.attempts.getOrDefault(key, 0);
        if (total <= 0) {
            return 0.0D;
        }
        return this.successes.getOrDefault(key, 0) / (double) total;
    }

    public boolean prefersSolo(String taskType) {
        return getCooperationRate(taskType) < 0.3D;
    }

    private static String normalize(String taskType) {
        return taskType == null ? "unknown" : taskType;
    }
}
