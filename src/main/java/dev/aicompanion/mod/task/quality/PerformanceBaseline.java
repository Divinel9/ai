package dev.aicompanion.mod.task.quality;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PerformanceBaseline {
    public static final int BASELINE_SAMPLE_COUNT = 50;

    private final Map<String, Float> sums = new LinkedHashMap<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    public void establishBaseline(Map<String, Float> currentMetrics) {
        if (currentMetrics == null || currentMetrics.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Float> entry : currentMetrics.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank()) {
                continue;
            }
            float metric = sanitize(entry.getValue());
            this.sums.merge(key, metric, Float::sum);
            this.counts.merge(key, 1, Integer::sum);
            if (this.counts.get(key) > BASELINE_SAMPLE_COUNT) {
                float previousAverage = this.sums.get(key) / this.counts.get(key);
                this.sums.put(key, previousAverage * BASELINE_SAMPLE_COUNT);
                this.counts.put(key, BASELINE_SAMPLE_COUNT);
            }
        }
    }

    public Map<String, Float> getBaseline() {
        Map<String, Float> baseline = new LinkedHashMap<>();
        for (Map.Entry<String, Float> entry : this.sums.entrySet()) {
            int count = Math.max(1, this.counts.getOrDefault(entry.getKey(), 1));
            baseline.put(entry.getKey(), entry.getValue() / count);
        }
        return Map.copyOf(baseline);
    }

    private static float sanitize(Float metric) {
        return metric == null ? 0.0f : Math.max(0.0f, metric);
    }
}
