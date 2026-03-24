package dev.aicompanion.mod.dialogue;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class SlangNormalizer {
    private static final Map<String, String> REPLACEMENTS = new LinkedHashMap<>();

    static {
        REPLACEMENTS.put("pls", "please");
        REPLACEMENTS.put("plz", "please");
        REPLACEMENTS.put("asap", "urgent");
        REPLACEMENTS.put("inv", "inventory");
        REPLACEMENTS.put("hp", "health");
        REPLACEMENTS.put("tp", "teleport");
        REPLACEMENTS.put("omw", "on my way");
    }

    public NormalizedText normalize(String text) {
        String resolved = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : REPLACEMENTS.entrySet()) {
            resolved = resolved.replace(entry.getKey(), entry.getValue());
        }
        return new NormalizedText(resolved.trim().replaceAll("\\s+", " "), !resolved.equals(text == null ? "" : text));
    }

    public record NormalizedText(String text, boolean changed) {
    }
}
