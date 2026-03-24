package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalElderGuardianResponse {
    static final int MINING_FATIGUE_DURATION = 6000;

    String respondToElderGuardian(boolean hasMiningFatigue, Map<String, Integer> inventory) {
        { String __r = respondToElderGuardian(hasMiningFatigue, inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToElderGuardian(boolean hasMiningFatigue, Map<String, Integer> inventory, String context, int failureCount) {
        int milk = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("milk_bucket", 0));
        String action = hasMiningFatigue && milk > 0 ? "drink_milk" : (hasMiningFatigue ? "retreat" : "engage");
        String normalizedContext = normalize(context);
        return "survival:elder_guardian:fatigue=" + hasMiningFatigue
            + ":action=" + action
            + ":duration=" + MINING_FATIGUE_DURATION
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, milk);
    }

    private String threatMode(String context, String action) {
        if ("retreat".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "drink_milk".equals(action) ? "cure" : "engage";
    }

    private String threatFocus(String context, int milk) {
        if (milk > 0) {
            return "milk";
        }
        if (containsAny(context, "guardian", "fatigue", "ocean")) {
            return "fatigue";
        }
        return "retreat";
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
