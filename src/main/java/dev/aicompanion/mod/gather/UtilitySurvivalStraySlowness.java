package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalStraySlowness {
    static final int STRAY_SLOWNESS_DURATION = 600;

    String respondToStraySlowness(boolean isSlowed, double health) {
        { String __r = respondToStraySlowness(isSlowed, health, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToStraySlowness(boolean isSlowed, double health, String context, int failureCount) {
        String action = !isSlowed ? "clear" : (health <= 8.0D ? "retreat" : "milk_or_cover");
        String normalizedContext = normalize(context);
        return "survival:stray_slowness:slowed=" + isSlowed
            + ":duration=" + STRAY_SLOWNESS_DURATION
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context, String action) {
        if ("retreat".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "cover";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "stray", "slowness", "snow")) {
            return "slow";
        }
        return "movement";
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
