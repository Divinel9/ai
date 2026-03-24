package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class UtilityLoomPatternLibrary {
    static final int LOOM_PATTERN_MAX = 40;

    private final Map<String, String> patterns = new LinkedHashMap<>();

    void registerPattern(String patternId, String description) {
        String normalizedId = normalize(patternId);
        if (this.patterns.size() >= LOOM_PATTERN_MAX && !this.patterns.containsKey(normalizedId)) {
            return;
        }
        this.patterns.put(normalizedId, normalize(description));
    }

    List<String> getAvailablePatterns() {
        return List.copyOf(this.patterns.keySet());
    }

    String getPatternDescription(String patternId) {
        return this.patterns.getOrDefault(normalize(patternId), "pattern");
    }

    boolean hasPattern(String patternId) {
        return this.patterns.containsKey(normalize(patternId));
    }

    String emitCode(String patternId, boolean available) {
        return "utility:loom:pattern=" + normalize(patternId) + ":available=" + available;
    }

    String emitCode() {
        String first = this.patterns.isEmpty() ? "none" : this.patterns.keySet().iterator().next();
        return "utility:loom:patterns=" + this.patterns.size() + ":first=" + first;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "pattern" : value.toLowerCase(Locale.ROOT);
    }
}
