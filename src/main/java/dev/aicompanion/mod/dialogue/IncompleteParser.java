package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IncompleteParser {
    static final List<String> INCOMPLETE_MARKERS = List.of("저기", "그거", "음...", "그니까");

    public boolean detectIncomplete(String input) {
        String normalized = input == null ? "" : input.trim();
        return INCOMPLETE_MARKERS.stream().anyMatch(normalized::contains);
    }

    public String extractIncompleteTopic(String input) {
        String normalized = input == null ? "" : input.trim();
        for (String marker : INCOMPLETE_MARKERS) {
            if (normalized.contains(marker)) {
                return marker;
            }
        }
        return "";
    }
}
