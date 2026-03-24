package dev.aicompanion.mod.observation;

import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ObservationRound2Support {
    private ObservationRound2Support() {
    }

    static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        int separator = normalized.lastIndexOf(':');
        if (separator >= 0 && separator + 1 < normalized.length()) {
            normalized = normalized.substring(separator + 1);
        }
        return normalized.replace(' ', '_');
    }

    static int countMatches(List<String> samples, String... tokens) {
        if (samples == null || samples.isEmpty() || tokens == null || tokens.length == 0) {
            return 0;
        }
        return (int) samples.stream()
            .map(ObservationRound2Support::normalize)
            .filter(sample -> {
                for (String token : tokens) {
                    if (sample.contains(normalize(token))) {
                        return true;
                    }
                }
                return false;
            })
            .count();
    }

    static boolean hasAny(List<String> samples, String... tokens) {
        return countMatches(samples, tokens) > 0;
    }

    static String dominant(List<String> samples) {
        if (samples == null || samples.isEmpty()) {
            return "none";
        }
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String sample : samples) {
            counts.merge(normalize(sample), 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    static int average(List<Integer> samples) {
        if (samples == null || samples.isEmpty()) {
            return 0;
        }
        return (int) Math.round(samples.stream().mapToInt(Integer::intValue).average().orElse(0.0D));
    }

    static int min(List<Integer> samples) {
        if (samples == null || samples.isEmpty()) {
            return 0;
        }
        return samples.stream().mapToInt(Integer::intValue).min().orElse(0);
    }

    static int max(List<Integer> samples) {
        if (samples == null || samples.isEmpty()) {
            return 0;
        }
        return samples.stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    static int relief(List<Integer> samples) {
        return Math.max(0, max(samples) - min(samples));
    }

    static int density(int matching, int total) {
        if (total <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, (int) Math.round((matching * 100.0D) / total)));
    }

    static int maxValue(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return values.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).max().orElse(0);
    }

    static int averageValue(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return (int) Math.round(values.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).average().orElse(0.0D));
    }

    static int sum(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        return values.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).sum();
    }

    static String dominantKey(Map<String, Integer> values) {
        if (values == null || values.isEmpty()) {
            return "none";
        }
        return values.entrySet().stream()
            .filter(entry -> entry.getValue() != null)
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .map(ObservationRound2Support::normalize)
            .orElse("none");
    }
}
