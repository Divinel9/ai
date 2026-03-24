package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySeasonAdapter {
    String strategy(String biomeId) {
        String normalized = normalize(biomeId);
        if (normalized.contains("snow") || normalized.contains("frozen") || normalized.contains("ice")) {
            return "indoor_firewood";
        }
        if (normalized.contains("desert") || normalized.contains("badlands")) {
            return "night_activity";
        }
        if (normalized.contains("jungle") || normalized.contains("swamp")) {
            return "elevated_paths";
        }
        return "normal";
    }

    String emitCode(String biomeId, String strategy) {
        String normalizedStrategy = strategy == null || strategy.isBlank() ? "normal" : strategy.toLowerCase(java.util.Locale.ROOT);
        return "survival:season:biome=" + normalize(biomeId) + ":strategy=" + normalizedStrategy;
    }

    String emitCode(String biomeId, String strategy, String context, int failureCount) {
        String normalizedStrategy = strategy == null || strategy.isBlank() ? "normal" : strategy.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:season:biome=" + normalize(biomeId)
            + ":strategy=" + normalizedStrategy
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + seasonMode(normalizedContext, normalizedStrategy)
            + ":focus=" + seasonFocus(normalizedContext, normalizedStrategy);
    }

    private String seasonMode(String context, String strategy) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "shelter";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "normal".equals(strategy) ? "steady" : "adapt";
    }

    private String seasonFocus(String context, String strategy) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "base";
        }
        if (strategy.contains("firewood")) {
            return "warmth";
        }
        if (strategy.contains("night")) {
            return "timing";
        }
        return "terrain";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String biomeId) {
        return biomeId == null || biomeId.isBlank() ? "plains" : biomeId.toLowerCase(Locale.ROOT);
    }
}
