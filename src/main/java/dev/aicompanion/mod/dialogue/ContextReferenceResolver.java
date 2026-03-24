package dev.aicompanion.mod.dialogue;

import java.util.Locale;

public final class ContextReferenceResolver {
    private static final String[] ACTION_REFS = {"그거", "그것", "아까 그거", "방금 그거"};
    private static final String[] LOCATION_REFS = {"아까 그곳", "거기", "그 장소", "그곳"};

    private ContextReferenceResolver() {
    }

    public static String resolveReference(String text, String lastAction, String lastLocation) {
        if (text == null || text.isBlank()) return text == null ? "" : text;
        String normalized = text.toLowerCase(Locale.ROOT);
        String result = text;
        if (lastLocation != null && !lastLocation.isBlank()) {
            for (String ref : LOCATION_REFS) {
                if (normalized.contains(ref)) {
                    result = result.replace(ref, lastLocation);
                    normalized = result.toLowerCase(Locale.ROOT);
                }
            }
        }
        if (lastAction != null && !lastAction.isBlank()) {
            for (String ref : ACTION_REFS) {
                if (normalized.contains(ref)) {
                    result = result.replace(ref, lastAction);
                    normalized = result.toLowerCase(Locale.ROOT);
                }
            }
        }
        return result;
    }
}
