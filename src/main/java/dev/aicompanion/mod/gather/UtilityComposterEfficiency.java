package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityComposterEfficiency {
    static final double COMPOSTER_FILL_THRESHOLD = 0.65D;

    double calculateEfficiency(String materialType, int quantity) {
        String normalized = normalize(materialType);
        double base = switch (normalized) {
            case "bread", "wheat", "potato" -> 0.85D;
            case "seeds", "kelp" -> 0.50D;
            default -> 0.25D;
        };
        return Math.min(1.0D, base * Math.max(0, quantity) / 8.0D);
    }

    boolean shouldCompost(String materialType, int quantity) {
        return calculateEfficiency(materialType, quantity) >= COMPOSTER_FILL_THRESHOLD;
    }

    int getBonemealYield(String materialType, int quantity) {
        return (int) Math.floor(calculateEfficiency(materialType, quantity) * 8.0D);
    }

    String emitCode(String materialType, double efficiency) {
        return "utility:composter:item="
            + normalize(materialType)
            + ":efficiency="
            + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, efficiency));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "material" : value.toLowerCase(Locale.ROOT);
    }
}
