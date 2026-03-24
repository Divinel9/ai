package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityTemperatureSimulator {
    String profile(String biomeId) {
        String normalized = normalize(biomeId);
        if (normalized.contains("snow") || normalized.contains("frozen") || normalized.contains("ice")) {
            return "cold";
        }
        if (normalized.contains("desert") || normalized.contains("badlands") || normalized.contains("nether")) {
            return "hot";
        }
        return "mild";
    }

    String action(String profile) {
        String normalized = profile == null ? "mild" : profile.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "cold" -> "firewood";
            case "hot" -> "shade";
            default -> "normal";
        };
    }

    String emitCode(String biomeId, String profile, String action) {
        return "survival:temperature:biome=" + normalize(biomeId)
            + ":profile=" + (profile == null || profile.isBlank() ? "mild" : profile.toLowerCase(java.util.Locale.ROOT))
            + ":action=" + (action == null || action.isBlank() ? "normal" : action.toLowerCase(java.util.Locale.ROOT));
    }

    String emitCode(String biomeId, String profile, String action, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:temperature:biome=" + normalize(biomeId)
            + ":profile=" + (profile == null || profile.isBlank() ? "mild" : profile.toLowerCase(Locale.ROOT))
            + ":action=" + (action == null || action.isBlank() ? "normal" : action.toLowerCase(Locale.ROOT))
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + temperatureMode(normalizedContext, profile)
            + ":focus=" + temperatureFocus(normalizedContext, profile);
    }

    private String temperatureMode(String context, String profile) {
        String normalizedProfile = profile == null ? "mild" : profile.toLowerCase(Locale.ROOT);
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if ("hot".equals(normalizedProfile) || "cold".equals(normalizedProfile)) {
            return "adjust";
        }
        return "steady";
    }

    private String temperatureFocus(String context, String profile) {
        String normalizedProfile = profile == null ? "mild" : profile.toLowerCase(Locale.ROOT);
        if ("cold".equals(normalizedProfile)) {
            return "warmth";
        }
        if ("hot".equals(normalizedProfile)) {
            return "cooldown";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "survival";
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
