package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class NegationDetector {
    static final String NEGATION_CODE = "nlu.negation";
    static final String NEGATION_STOP_CODE = "nlu.negation_stop";
    private NegationDetector() {
    }

    public static boolean isNegated(String text, List<String> suffixes, List<String> prefixes) {
        String normalized = normalize(text);
        return containsAny(normalized, suffixes) || containsAny(normalized, prefixes);
    }

    public static String extractNegatedCore(String text) {
        String normalized = normalize(text);
        String stripped = normalized;
        for (String prefix : RegistryLexicon.getNegationStrippingPrefixes()) {
            stripped = stripped.replace(prefix, "");
        }
        for (Map.Entry<String, String> entry : RegistryLexicon.getNegationReplacements().entrySet()) {
            stripped = stripped.replace(entry.getKey(), entry.getValue());
        }
        return stripped.trim();
    }

    public static Optional<String> extractNegatedAction(String text) {
        String normalized = normalize(text);
        if (normalized.isBlank()) return Optional.empty();
        for (String marker : RegistryLexicon.getNegationActionMarkers()) {
            int idx = normalized.indexOf(marker);
            if (idx >= 0) {
                String before = normalized.substring(0, idx).trim();
                if (!before.isBlank()) {
                    String[] words = before.split("\\s+");
                    return Optional.of(words[words.length - 1]);
                }
            }
        }
        return Optional.empty();
    }

    public static String detectNegation(String playerMessage) {
        String normalized = normalize(playerMessage);
        if (RegistryLexicon.matchesNegationStop(normalized)) {
            return NEGATION_STOP_CODE;
        }
        if (RegistryLexicon.matchesNegationProhibit(normalized)) {
            return NEGATION_CODE;
        }
        return "";
    }

    private static boolean containsAny(String text, List<String> patterns) {
        if (text.isBlank() || patterns == null || patterns.isEmpty()) {
            return false;
        }
        for (String pattern : patterns) {
            if (pattern != null && !pattern.isBlank() && text.contains(pattern.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
