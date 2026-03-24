package dev.aicompanion.mod.observation;

import java.util.Locale;
import java.util.Map;

final class ObservationAdapterSupport {
    private ObservationAdapterSupport() {
    }

    static String normalizeToken(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains(":")) {
            normalized = normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalized.replace(' ', '_');
    }

    static String dominantKey(Map<String, Integer> counts) {
        if (counts == null || counts.isEmpty()) {
            return "none";
        }
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    static int sumCounts(Map<String, Integer> counts) {
        if (counts == null || counts.isEmpty()) {
            return 0;
        }
        return counts.values().stream().mapToInt(value -> Math.max(0, value == null ? 0 : value)).sum();
    }

    static int ratioPercent(int numerator, int denominator) {
        if (denominator <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, (int) Math.round((numerator * 100.0D) / denominator)));
    }
}
