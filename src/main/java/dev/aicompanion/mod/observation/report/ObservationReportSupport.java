package dev.aicompanion.mod.observation.report;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ObservationReportSupport {
    private ObservationReportSupport() {
    }

    static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    static int sum(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return values.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).sum();
    }

    static int average(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return (int) Math.round(values.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).average().orElse(0.0D));
    }

    static String dominant(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return "none";
        }
        Map<String, Integer> safe = new LinkedHashMap<>();
        values.forEach((key, value) -> safe.put(normalize(key), value == null ? 0 : value));
        return safe.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    static String join(List<String> values, int limit) {
        if (values == null || values.isEmpty() || limit <= 0) {
            return "";
        }
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .limit(limit)
            .map(ObservationReportSupport::normalize)
            .reduce((left, right) -> left + "," + right)
            .orElse("");
    }
}
