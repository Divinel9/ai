package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalSwarmResponse {
    static final int SWARM_FLEE_THRESHOLD = 5;

    String respondToSwarm(int hostileCount, double health, boolean hasEscape) {
        { String __r = respondToSwarm(hostileCount, health, hasEscape, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToSwarm(int hostileCount, double health, boolean hasEscape, String context, int failureCount) {
        int safeHostileCount = Math.max(0, hostileCount);
        String action = safeHostileCount >= SWARM_FLEE_THRESHOLD || health <= 8.0D
            ? (hasEscape ? "flee" : "barricade")
            : "fight";
        String normalizedContext = normalize(context);
        return "survival:swarm:count=" + safeHostileCount
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, hasEscape, health);
    }

    private String threatMode(String context, String action) {
        if ("barricade".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "flee".equals(action) ? "escape" : "engage";
    }

    private String threatFocus(String context, boolean hasEscape, double health) {
        if (health <= 8.0D) {
            return "health";
        }
        if (hasEscape) {
            return "escape";
        }
        if (containsAny(context, "swarm", "hostile", "mob")) {
            return "crowd";
        }
        return "pressure";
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
