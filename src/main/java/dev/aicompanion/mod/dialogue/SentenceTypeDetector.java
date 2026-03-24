package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class SentenceTypeDetector {
    private SentenceTypeDetector() {
    }

    public static SentenceType detect(String text) {
        String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return SentenceType.DECLARATIVE;
        }
        if (normalized.endsWith("?") || endsWithAny(normalized, RegistryLexicon.getInterrogativeSuffixes())) {
            return SentenceType.INTERROGATIVE;
        }
        if (normalized.endsWith("해줘")
            || normalized.endsWith("해")
            || normalized.endsWith("줘")
            || normalized.endsWith("가")
            || normalized.endsWith("봐")) {
            return SentenceType.IMPERATIVE;
        }
        return SentenceType.DECLARATIVE;
    }

    private static boolean endsWithAny(String text, List<String> suffixes) {
        if (text.isBlank() || suffixes == null || suffixes.isEmpty()) {
            return false;
        }
        for (String suffix : suffixes) {
            if (suffix != null && !suffix.isBlank() && text.endsWith(suffix.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
