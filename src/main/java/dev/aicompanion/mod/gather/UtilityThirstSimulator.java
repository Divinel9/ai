package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityThirstSimulator {
    int waterNeed(String biomeId, boolean carryingWater) {
        String normalized = normalize(biomeId);
        if (normalized.contains("desert") || normalized.contains("badlands")) {
            return carryingWater ? 1 : 2;
        }
        if (normalized.contains("savanna")) {
            return carryingWater ? 0 : 1;
        }
        return 0;
    }

    String emitCode(String biomeId, int waterNeed, boolean carryingWater) {
        return "survival:thirst:biome=" + normalize(biomeId) + ":need=" + Math.max(0, waterNeed) + ":carry_water=" + carryingWater;
    }

    String emitCode(String biomeId, int waterNeed, boolean carryingWater, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:thirst:biome=" + normalize(biomeId)
            + ":need=" + Math.max(0, waterNeed)
            + ":carry_water=" + carryingWater
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + thirstMode(normalizedContext, waterNeed, carryingWater)
            + ":focus=" + thirstFocus(normalizedContext);
    }

    private String thirstMode(String context, int waterNeed, boolean carryingWater) {
        if (waterNeed > 1 && !carryingWater) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return waterNeed > 0 ? "hydrate" : "steady";
    }

    private String thirstFocus(String context) {
        if (containsAny(context, "desert", "badlands", "savanna")) {
            return "heat";
        }
        if (containsAny(context, "return", "origin", "route")) {
            return "travel";
        }
        return "water";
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
