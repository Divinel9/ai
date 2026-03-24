package dev.aicompanion.mod.task.metrics;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TaskMetrics {
    private final Map<String, Map<String, Double>> metrics = new LinkedHashMap<>();

    public void recordMetric(String taskId, String metric, double value) {
        if (taskId == null || taskId.isBlank() || metric == null || metric.isBlank()) {
            return;
        }
        this.metrics.computeIfAbsent(taskId, ignored -> new LinkedHashMap<>()).put(metric, value);
    }

    public double getMetric(String taskId, String metric) {
        return this.metrics.getOrDefault(taskId, Map.of()).getOrDefault(metric, 0.0D);
    }
}
