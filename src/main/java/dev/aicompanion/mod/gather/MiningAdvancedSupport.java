package dev.aicompanion.mod.gather;

import java.util.Locale;

final class MiningAdvancedSupport {
    private MiningAdvancedSupport() {
    }

    static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    static boolean matches(String query, String... tokens) {
        String normalized = normalize(query);
        if (tokens == null) {
            return false;
        }
        for (String token : tokens) {
            if (!normalize(token).isBlank() && normalized.contains(normalize(token))) {
                return true;
            }
        }
        return false;
    }

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    static String grade(int primary, int secondary) {
        int score = Math.max(0, primary * 2 + secondary);
        if (score >= 8) {
            return "high";
        }
        if (score >= 3) {
            return "medium";
        }
        return "low";
    }
}
