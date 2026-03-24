package dev.aicompanion.mod.dialogue;

import java.util.Map;

public final class TypoCorrector {
    private static final Map<String, String> CORRECTIONS = Map.of(
        "invetory", "inventory",
        "sheild", "shield",
        "dimond", "diamond",
        "navgation", "navigation",
        "retunr", "return"
    );

    public Correction correct(String token) {
        String resolved = token == null ? "" : token.trim().toLowerCase();
        String corrected = CORRECTIONS.getOrDefault(resolved, resolved);
        return new Correction(corrected, !corrected.equals(resolved));
    }

    public record Correction(String corrected, boolean changed) {
    }
}
