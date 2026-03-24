package dev.aicompanion.mod.gather;

import java.util.Locale;

final class GatherAdvancedSupport {
    private GatherAdvancedSupport() {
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

    static String season(long currentTick) {
        long day = Math.max(0L, currentTick / 24000L);
        return switch ((int) (day % 4L)) {
            case 1 -> "summer";
            case 2 -> "autumn";
            case 3 -> "winter";
            default -> "spring";
        };
    }
}
