package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.Map;

public final class OptimalStrategySelector {
    public static final float STRATEGY_EXPLORE_RATE = 0.1f;

    public String selectStrategy(String taskType, Map<String, Float> strategyScores) {
        if (strategyScores == null || strategyScores.isEmpty()) {
            return normalize(taskType) + ":default";
        }
        return strategyScores.entrySet().stream()
            .max(Map.Entry.<String, Float>comparingByValue(Comparator.nullsLast(Float::compareTo))
                .thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey)
            .orElse(normalize(taskType) + ":default");
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? "task" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
