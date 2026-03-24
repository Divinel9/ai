package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityFoodEmergencySourcing {
    String choose(boolean cropsNearby, boolean animalsNearby, boolean fishable, boolean storageAvailable) {
        if (cropsNearby) {
            return "harvest";
        }
        if (storageAvailable) {
            return "withdraw";
        }
        if (animalsNearby) {
            return "slaughter";
        }
        if (fishable) {
            return "fish";
        }
        return "forage";
    }

    String emitCode(String source) {
        String normalizedSource = source == null || source.isBlank() ? "forage" : source.toLowerCase(java.util.Locale.ROOT);
        return "survival:food_emergency:source=" + normalizedSource;
    }

    String emitCode(String source, String context, int failureCount) {
        String normalizedSource = source == null || source.isBlank() ? "forage" : source.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:food_emergency:source=" + normalizedSource
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + sourceMode(normalizedContext, normalizedSource)
            + ":focus=" + sourceFocus(normalizedContext, normalizedSource);
    }

    private String sourceMode(String context, String source) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "withdraw".equals(source) || "harvest".equals(source) ? "secure" : "scavenge";
    }

    private String sourceFocus(String context, String source) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "safe_food";
        }
        if ("withdraw".equals(source)) {
            return "storage";
        }
        if ("harvest".equals(source)) {
            return "farm";
        }
        return "food";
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
