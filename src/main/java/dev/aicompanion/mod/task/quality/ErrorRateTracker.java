package dev.aicompanion.mod.task.quality;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class ErrorRateTracker {
    public static final float ERROR_RATE_WARNING = 0.3f;
    private final Map<String, Deque<Boolean>> results = new HashMap<>();

    public float getErrorRate(String taskType, int windowSize) {
        Deque<Boolean> window = this.results.get(normalize(taskType));
        if (window == null || window.isEmpty()) {
            return 0.0f;
        }
        int safeWindowSize = Math.max(1, windowSize);
        int errors = 0;
        int total = 0;
        int skipped = Math.max(0, window.size() - safeWindowSize);
        int index = 0;
        for (Boolean error : window) {
            if (index++ < skipped) {
                continue;
            }
            if (Boolean.TRUE.equals(error)) {
                errors++;
            }
            total++;
        }
        return total == 0 ? 0.0f : errors / (float) total;
    }

    public void recordError(String taskType, String errorCode) {
        String normalizedTaskType = normalize(taskType);
        if (normalizedTaskType.isBlank()) {
            return;
        }
        Deque<Boolean> window = this.results.computeIfAbsent(normalizedTaskType, ignored -> new ArrayDeque<>());
        window.addLast(errorCode != null && !errorCode.isBlank());
        while (window.size() > 100) {
            window.removeFirst();
        }
    }

    private static String normalize(String taskType) {
        return taskType == null ? "" : taskType.trim().toLowerCase(Locale.ROOT);
    }
}
