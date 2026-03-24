package dev.aicompanion.mod.dialogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExclamationFilter {
    private ExclamationFilter() {
    }

    public static boolean isExclamationOnly(String text, List<String> patterns) {
        String stripped = stripExclamations(text, patterns);
        return !textOrEmpty(text).isBlank() && stripped.isBlank();
    }

    public static String stripExclamations(String text, List<String> patterns) {
        String normalized = textOrEmpty(text).trim();
        if (normalized.isBlank() || patterns == null || patterns.isEmpty()) {
            return normalized;
        }
        String[] tokens = normalized.split("\\s+");
        List<String> kept = new ArrayList<>();
        for (String token : tokens) {
            String lowered = token.toLowerCase(Locale.ROOT);
            boolean exclamation = patterns.stream()
                .filter(pattern -> pattern != null && !pattern.isBlank())
                .map(pattern -> pattern.toLowerCase(Locale.ROOT))
                .anyMatch(lowered::equals);
            if (!exclamation) {
                kept.add(token);
            }
        }
        return String.join(" ", kept).trim();
    }

    private static String textOrEmpty(String text) {
        return text == null ? "" : text;
    }
}
