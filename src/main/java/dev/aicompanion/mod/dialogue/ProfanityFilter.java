package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class ProfanityFilter {
    static final String STATUS_PROFANITY_WARNING = "nlu:profanity:warning";
    private static final List<String> PROFANITY_MARKERS = List.of("씨발", "병신", "지랄");

    public String filterProfanity(String input) {
        String normalized = input == null ? "" : input.trim();
        return PROFANITY_MARKERS.stream().anyMatch(normalized::contains) ? STATUS_PROFANITY_WARNING : "";
    }

    public String sanitize(String input) {
        String normalized = input == null ? "" : input;
        String sanitized = normalized;
        for (String marker : PROFANITY_MARKERS) {
            sanitized = sanitized.replace(marker, "***");
        }
        return sanitized;
    }
}
