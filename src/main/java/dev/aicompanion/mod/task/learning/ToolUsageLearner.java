package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class ToolUsageLearner {
    public static final int TOOL_LEARNING_SAMPLES = 5;
    private final Map<String, int[]> toolOutcomes = new HashMap<>();

    public void recordToolUse(String toolType, String taskType, boolean effective) {
        String key = key(toolType, taskType);
        if (key.isBlank()) {
            return;
        }
        int[] counts = this.toolOutcomes.computeIfAbsent(key, ignored -> new int[2]);
        counts[effective ? 0 : 1]++;
    }

    public String getBestTool(String taskType) {
        String normalizedTaskType = normalize(taskType);
        if (normalizedTaskType.isBlank()) {
            return "";
        }
        return this.toolOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().endsWith(":" + normalizedTaskType))
            .filter(entry -> entry.getValue()[0] + entry.getValue()[1] >= TOOL_LEARNING_SAMPLES)
            .max(Comparator.<Map.Entry<String, int[]>>comparingDouble(entry -> successRate(entry.getValue()))
                .thenComparing(Map.Entry::getKey))
            .map(entry -> entry.getKey().substring(0, entry.getKey().indexOf(':')))
            .orElse("");
    }

    private static double successRate(int[] counts) {
        int total = counts[0] + counts[1];
        return total == 0 ? 0.0d : counts[0] / (double) total;
    }

    private static String key(String toolType, String taskType) {
        String normalizedToolType = normalize(toolType);
        String normalizedTaskType = normalize(taskType);
        if (normalizedToolType.isBlank() || normalizedTaskType.isBlank()) {
            return "";
        }
        return normalizedToolType + ":" + normalizedTaskType;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
