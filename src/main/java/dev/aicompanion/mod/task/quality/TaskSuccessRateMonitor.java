package dev.aicompanion.mod.task.quality;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class TaskSuccessRateMonitor {
    public static final int SUCCESS_RATE_MIN_SAMPLES = 5;
    private final Map<String, Deque<Boolean>> results = new LinkedHashMap<>();

    public void recordResult(String taskType, boolean success) {
        if (taskType == null || taskType.isBlank()) {
            return;
        }
        Deque<Boolean> window = this.results.computeIfAbsent(taskType.trim().toLowerCase(java.util.Locale.ROOT), ignored -> new ArrayDeque<>());
        window.addLast(success);
        while (window.size() > 100) {
            window.removeFirst();
        }
    }

    public Map<String, Float> getSuccessRates(int windowSize) {
        int safeWindowSize = Math.max(1, windowSize);
        return this.results.entrySet().stream()
            .filter(entry -> entry.getValue().size() >= SUCCESS_RATE_MIN_SAMPLES)
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> successRate(entry.getValue(), safeWindowSize),
                (left, right) -> right,
                LinkedHashMap::new
            ));
    }

    private static float successRate(Deque<Boolean> values, int windowSize) {
        int skipped = Math.max(0, values.size() - windowSize);
        int successes = 0;
        int total = 0;
        int index = 0;
        for (Boolean value : values) {
            if (index++ < skipped) {
                continue;
            }
            if (Boolean.TRUE.equals(value)) {
                successes++;
            }
            total++;
        }
        return total == 0 ? 0.0f : successes / (float) total;
    }
}
