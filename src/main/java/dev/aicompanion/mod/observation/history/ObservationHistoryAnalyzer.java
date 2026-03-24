package dev.aicompanion.mod.observation.history;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ObservationHistoryAnalyzer {
    public static final int PATTERN_THRESHOLD = 3;
    public static final int HISTORY_WINDOW_SIZE = 100;
    public static final float PATTERN_CONFIDENCE_THRESHOLD = 0.7f;

    public Map<String, Integer> findPattern(List<String> history) {
        if (history == null || history.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String entry : history) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            counts.merge(entry, 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .filter(entry -> entry.getValue() >= PATTERN_THRESHOLD)
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), LinkedHashMap::putAll);
    }

    public String emitPatternCode(String type, int frequency) {
        return "observation:pattern:type=" + type + ":frequency=" + frequency;
    }

    public Optional<String> detectPattern(List<ObservationRecord> history) {
        if (history == null || history.isEmpty()) {
            return Optional.empty();
        }
        List<ObservationRecord> window = history.stream()
            .filter(record -> record != null && record.type() != null && !record.type().isBlank())
            .limit(HISTORY_WINDOW_SIZE)
            .toList();
        if (window.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ObservationRecord record : window) {
            String key = record.type() + "@hour=" + (record.gameTime() % 24000L) / 1000L;
            counts.merge(key, 1, Integer::sum);
        }
        int size = window.size();
        return counts.entrySet().stream()
            .map(entry -> new PatternMatch(entry.getKey(), entry.getValue() / (float) size))
            .filter(match -> match.confidence() >= PATTERN_CONFIDENCE_THRESHOLD)
            .max(java.util.Comparator.comparingDouble(PatternMatch::confidence))
            .map(match -> "observation:pattern_detected:type=" + match.type()
                + ":confidence=" + String.format(java.util.Locale.ROOT, "%.2f", match.confidence()));
    }

    public record ObservationRecord(String type, long gameTime) {
    }

    private record PatternMatch(String type, float confidence) {
    }
}
