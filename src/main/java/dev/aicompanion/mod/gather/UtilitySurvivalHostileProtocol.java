package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalHostileProtocol {
    static final double HEALTH_FLEE_THRESHOLD = 6.0D;

    String activateProtocol(String mobType, int count, double companionHealth) {
        { String __r = activateProtocol(mobType, count, companionHealth, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String activateProtocol(String mobType, int count, double companionHealth, String context, int failureCount) {
        String safeMobType = mobType == null || mobType.isBlank() ? "unknown" : mobType;
        int safeCount = Math.max(0, count);
        String mode;
        if (companionHealth <= HEALTH_FLEE_THRESHOLD || safeCount >= 5) {
            mode = "evacuate";
        } else if ("creeper".equals(safeMobType)) {
            mode = "distance";
        } else if ("skeleton".equals(safeMobType)) {
            mode = "cover";
        } else {
            mode = "engage";
        }
        String normalizedContext = normalize(context);
        return "survival:hostile_protocol:mob=" + safeMobType
            + ":count=" + safeCount
            + ":mode=" + mode
            + ":pressure=" + Math.max(0, failureCount)
            + ":state=" + protocolState(normalizedContext, mode)
            + ":focus=" + protocolFocus(normalizedContext, safeMobType);
    }

    private String protocolState(String context, String mode) {
        if ("evacuate".equals(mode) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "engage".equals(mode) ? "combat" : "guard";
    }

    private String protocolFocus(String context, String mobType) {
        if (containsAny(context, "night", "sleep", "bed", "phantom")) {
            return "shelter";
        }
        return mobType == null || mobType.isBlank() ? "hostile" : mobType.toLowerCase(Locale.ROOT);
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
