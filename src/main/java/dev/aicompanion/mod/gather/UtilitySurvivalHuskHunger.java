package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalHuskHunger {
    static final int HUSK_HUNGER_DURATION = 140;

    String respondToHuskHunger(boolean hasHungerEffect, int foodLevel) {
        { String __r = respondToHuskHunger(hasHungerEffect, foodLevel, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToHuskHunger(boolean hasHungerEffect, int foodLevel, String context, int failureCount) {
        String action = hasHungerEffect && foodLevel <= 8 ? "eat_fast" : (hasHungerEffect ? "monitor" : "clear");
        String normalizedContext = normalize(context);
        return "survival:husk_hunger:active=" + hasHungerEffect
            + ":duration=" + HUSK_HUNGER_DURATION
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context, String action) {
        if ("eat_fast".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "hunger", "food", "husk")) {
            return "food";
        }
        return "effect";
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
