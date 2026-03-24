package dev.aicompanion.mod.task.quality;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class PerformanceMetricsCollector {
    public static final int METRICS_RETENTION_TICKS = 72000;
    private final Map<String, Deque<MetricSample>> metrics = new LinkedHashMap<>();

    public void recordMetric(String metricName, float value, long tick) {
        if (metricName == null || metricName.isBlank()) {
            return;
        }
        Deque<MetricSample> samples = this.metrics.computeIfAbsent(metricName, ignored -> new ArrayDeque<>());
        samples.addLast(new MetricSample(Math.max(0.0f, value), Math.max(0L, tick)));
        while (!samples.isEmpty() && samples.peekFirst().tick() < Math.max(0L, tick) - METRICS_RETENTION_TICKS) {
            samples.removeFirst();
        }
    }

    public Map<String, Float> getAverages(int windowTicks) {
        long safeWindowTicks = Math.max(1L, windowTicks);
        return java.util.Collections.unmodifiableMap(
            this.metrics.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> averageWithinWindow(entry.getValue(), safeWindowTicks),
                    (left, right) -> right,
                    LinkedHashMap::new
                ))
        );
    }

    private static float averageWithinWindow(Deque<MetricSample> samples, long windowTicks) {
        long latestTick = samples.peekLast().tick();
        long lowerBound = Math.max(0L, latestTick - windowTicks);
        float total = 0.0f;
        int count = 0;
        for (MetricSample sample : samples) {
            if (sample.tick() < lowerBound) {
                continue;
            }
            total += sample.value();
            count++;
        }
        return count == 0 ? 0.0f : total / count;
    }

    private record MetricSample(float value, long tick) {}
}
