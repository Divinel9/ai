package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalFreezingResponse {
    static final int FREEZE_DAMAGE_TICK = 140;

    String respondToFreezing(int freezeTicks, boolean hasLeatherArmor) {
        { String __r = respondToFreezing(freezeTicks, hasLeatherArmor, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToFreezing(int freezeTicks, boolean hasLeatherArmor, String context, int failureCount) {
        int safeFreezeTicks = Math.max(0, freezeTicks);
        String action = hasLeatherArmor ? "wear_leather" : (safeFreezeTicks >= FREEZE_DAMAGE_TICK ? "heat_source" : "move");
        String normalizedContext = normalize(context);
        return "survival:freezing:ticks=" + safeFreezeTicks
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + freezingMode(normalizedContext, action)
            + ":focus=" + freezingFocus(normalizedContext, hasLeatherArmor);
    }

    private String freezingMode(String context, String action) {
        if ("heat_source".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "adapt";
    }

    private String freezingFocus(String context, boolean hasLeatherArmor) {
        if (!hasLeatherArmor) {
            return "armor";
        }
        if (containsAny(context, "snow", "frozen", "ice")) {
            return "cold";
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
