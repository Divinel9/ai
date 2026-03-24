package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class NegationParser {
    static final List<String> NEGATION_MARKERS = List.of("하지 마", "하지마", "지 마", "지마", "멈춰", "중단");
    static final List<String> FULL_STOP_MARKERS = List.of("그만해", "그만", "다 멈춰", "전부 중단");

    public boolean parseNegation(String input) {
        String normalized = input == null ? "" : input.trim();
        return NEGATION_MARKERS.stream().anyMatch(normalized::contains);
    }

    public boolean parseFullStop(String input) {
        String normalized = input == null ? "" : input.trim();
        return FULL_STOP_MARKERS.stream().anyMatch(normalized::contains);
    }

    public String extractNegatedCore(String input) {
        String normalized = input == null ? "" : input.trim();
        for (String marker : NEGATION_MARKERS) {
            int index = normalized.indexOf(marker);
            if (index > 0) {
                return normalized.substring(0, index).trim();
            }
        }
        return "";
    }
}
