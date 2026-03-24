package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class TimingOptimizationLearner {
    public static final int TIMING_BUCKETS = 4;
    private static final long FULL_DAY_TICKS = 24000L;
    private final Map<String, int[]> timingOutcomes = new HashMap<>();

    public void recordTiming(String taskType, long timeOfDay, boolean success) {
        String key = key(taskType, bucketFor(timeOfDay));
        if (key.isBlank()) {
            return;
        }
        int[] counts = this.timingOutcomes.computeIfAbsent(key, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
    }

    public Optional<Long> getBestTime(String taskType) {
        String normalizedTaskType = normalize(taskType);
        if (normalizedTaskType.isBlank()) {
            return Optional.empty();
        }
        return this.timingOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(normalizedTaskType + ":"))
            .max(Comparator.<Map.Entry<String, int[]>>comparingDouble(entry -> successRate(entry.getValue()))
                .thenComparing(Map.Entry::getKey))
            .map(entry -> midpointForBucket(Integer.parseInt(entry.getKey().substring(entry.getKey().indexOf(':') + 1))));
    }

    private static double successRate(int[] counts) {
        int total = counts[0] + counts[1];
        return total == 0 ? 0.0d : counts[0] / (double) total;
    }

    private static String key(String taskType, int bucket) {
        String normalizedTaskType = normalize(taskType);
        if (normalizedTaskType.isBlank()) {
            return "";
        }
        return normalizedTaskType + ":" + bucket;
    }

    private static int bucketFor(long timeOfDay) {
        long safeTime = Math.floorMod(timeOfDay, FULL_DAY_TICKS);
        long bucketSize = FULL_DAY_TICKS / TIMING_BUCKETS;
        return (int) Math.min(TIMING_BUCKETS - 1, safeTime / bucketSize);
    }

    private static long midpointForBucket(int bucket) {
        long bucketSize = FULL_DAY_TICKS / TIMING_BUCKETS;
        return bucket * bucketSize + bucketSize / 2L;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
