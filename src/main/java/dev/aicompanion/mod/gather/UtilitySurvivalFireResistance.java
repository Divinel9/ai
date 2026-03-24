package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalFireResistance {
    static final int FIRE_RESIST_DURATION_TICKS = 4800;

    String prioritizeFireResistance(String dimension, Map<String, Integer> potions) {
        { String __r = prioritizeFireResistance(dimension, potions, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String prioritizeFireResistance(String dimension, Map<String, Integer> potions, String context, int failureCount) {
        String safeDimension = dimension == null || dimension.isBlank() ? "overworld" : dimension;
        int count = potions == null ? 0 : Math.max(0, potions.getOrDefault("fire_resistance", 0));
        boolean priority = "the_nether".equals(safeDimension) || count <= 0;
        String normalizedContext = normalize(context);
        return "survival:fire_resistance:dimension=" + safeDimension
            + ":count=" + count
            + ":priority=" + priority
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + fireMode(normalizedContext, priority)
            + ":focus=" + fireFocus(normalizedContext, safeDimension);
    }

    private String fireMode(String context, boolean priority) {
        if (priority && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return priority ? "prepare" : "steady";
    }

    private String fireFocus(String context, String dimension) {
        if ("the_nether".equals(dimension)) {
            return "nether";
        }
        if (containsAny(context, "lava", "fire")) {
            return "fire";
        }
        return "resistance";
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
