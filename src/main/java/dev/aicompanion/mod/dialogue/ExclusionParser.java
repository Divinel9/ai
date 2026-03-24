package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Optional;

public final class ExclusionParser {
    static final List<String> EXCLUSION_MARKERS = List.of("말고", "빼고", "제외하고");
    private static final List<String> REPLACEMENT_HINTS = List.of("대신", "그냥", "이거", "저거", "그거");

    public Optional<String> parseExclusion(String input) {
        String normalized = normalize(input);
        for (String marker : EXCLUSION_MARKERS) {
            int index = normalized.indexOf(marker);
            if (index > 0) {
                String before = normalized.substring(0, index).trim();
                String after = normalized.substring(index + marker.length()).trim();
                if (!before.isBlank() && !looksLikeReplacement(after)) {
                    return Optional.of(before);
                }
            }
        }
        return Optional.empty();
    }

    public Optional<String> parseExcludedTarget(String input) {
        String normalized = normalize(input);
        for (String marker : EXCLUSION_MARKERS) {
            int index = normalized.indexOf(marker);
            if (index >= 0) {
                String after = normalized.substring(index + marker.length()).trim();
                if (!after.isBlank() && !looksLikeReplacement(after)) {
                    return Optional.of(after);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean looksLikeReplacement(String after) {
        if (after == null || after.isBlank()) {
            return false;
        }
        String candidate = stripLeadingHints(after);
        if (candidate.isBlank()) {
            return false;
        }
        if (containsResolvableTarget(candidate)) {
            return true;
        }
        if (candidate.contains(" ")) {
            String firstToken = candidate.substring(0, candidate.indexOf(' ')).trim();
            return containsResolvableTarget(firstToken);
        }
        return false;
    }

    private static String stripLeadingHints(String value) {
        String candidate = value.trim();
        for (String hint : REPLACEMENT_HINTS) {
            if (candidate.startsWith(hint + " ")) {
                candidate = candidate.substring(hint.length()).trim();
            }
        }
        return candidate;
    }

    private static boolean containsResolvableTarget(String text) {
        return !RegistryLexicon.resolveEntity(text).isBlank()
            || !RegistryLexicon.resolveBlock(text).isBlank()
            || !RegistryLexicon.resolveItem(text).isBlank()
            || !RegistryLexicon.resolveInteractable(text).isBlank()
            || "이거".equals(text)
            || "저거".equals(text)
            || "그거".equals(text);
    }

    private static String normalize(String input) {
        return input == null ? "" : input.trim().replaceAll("\\s+", " ");
    }
}
