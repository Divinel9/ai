package dev.aicompanion.mod.observation.scanner;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ScannerSurfaceSupport {
    private ScannerSurfaceSupport() {
    }

    static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    static String dominant(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "none";
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String value : values) {
            counts.merge(normalize(value), 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    static int unique(List<String> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return (int) values.stream().filter(value -> value != null && !value.isBlank()).map(ScannerSurfaceSupport::normalize).distinct().count();
    }

    static int count(List<String> values, String... tokens) {
        if (values == null || values.isEmpty() || tokens == null || tokens.length == 0) {
            return 0;
        }
        return (int) values.stream()
            .map(ScannerSurfaceSupport::normalize)
            .filter(value -> {
                for (String token : tokens) {
                    if (value.contains(normalize(token))) {
                        return true;
                    }
                }
                return false;
            })
            .count();
    }

    static int density(int matching, int total) {
        if (total <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, (int) Math.round((matching * 100.0D) / total)));
    }

    static int average(List<Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return (int) Math.round(values.stream().mapToInt(Integer::intValue).average().orElse(0.0D));
    }

    static int min(List<Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return values.stream().mapToInt(Integer::intValue).min().orElse(0);
    }

    static int max(List<Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return values.stream().mapToInt(Integer::intValue).max().orElse(0);
    }
}
