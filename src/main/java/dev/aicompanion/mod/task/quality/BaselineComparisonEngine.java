package dev.aicompanion.mod.task.quality;

import java.util.LinkedHashMap;
import java.util.Map;

public final class BaselineComparisonEngine {
    public static final int DEVIATION_WARNING_PERCENT = 20;

    public Map<String, Float> compareToBaseline(Map<String, Float> current, Map<String, Float> baseline) {
        if (current == null || current.isEmpty() || baseline == null || baseline.isEmpty()) {
            return Map.of();
        }
        Map<String, Float> deviations = new LinkedHashMap<>();
        for (Map.Entry<String, Float> entry : current.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank() || !baseline.containsKey(key)) {
                continue;
            }
            float baselineValue = Math.max(0.0001f, sanitize(baseline.get(key)));
            float currentValue = sanitize(entry.getValue());
            float deltaPercent = ((currentValue - baselineValue) / baselineValue) * 100.0f;
            deviations.put(key, deltaPercent);
        }
        return Map.copyOf(deviations);
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, value);
    }
}
