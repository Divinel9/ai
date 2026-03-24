package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilitySurvivalBriefing {
    static final String BRIEFING_STATUS_SAFE = "survival.briefing.safe";

    String generateBriefing(double health, int foodLevel, Map<String, Integer> inventory, String dimension) {
        int torches = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("torch", 0));
        String safeDimension = dimension == null || dimension.isBlank() ? "overworld" : dimension;
        String status = health >= 12.0D && foodLevel >= 12 ? BRIEFING_STATUS_SAFE : "survival.briefing.risk";
        return "survival:briefing:status=" + status + ":health=" + Math.max(0, Math.round(health))
            + ":food=" + Math.max(0, foodLevel) + ":torches=" + torches + ":dimension=" + safeDimension;
    }

    String generateBriefing(double health, int foodLevel, Map<String, Integer> inventory, String dimension, String context, int failureCount) {
        int torches = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("torch", 0));
        String safeDimension = dimension == null || dimension.isBlank() ? "overworld" : dimension;
        String status = health >= 12.0D && foodLevel >= 12 ? BRIEFING_STATUS_SAFE : "survival.briefing.risk";
        String normalizedContext = normalize(context);
        return "survival:briefing:status=" + status
            + ":health=" + Math.max(0, Math.round(health))
            + ":food=" + Math.max(0, foodLevel)
            + ":torches=" + torches
            + ":dimension=" + safeDimension
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + briefingMode(status, normalizedContext)
            + ":focus=" + briefingFocus(normalizedContext);
    }

    private String briefingMode(String status, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return BRIEFING_STATUS_SAFE.equals(status) ? "steady" : "warn";
    }

    private String briefingFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
