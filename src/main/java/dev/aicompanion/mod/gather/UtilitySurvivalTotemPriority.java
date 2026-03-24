package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalTotemPriority {
    static final double TOTEM_EQUIP_HEALTH_THRESHOLD = 10.0D;

    boolean shouldEquipTotem(double health, boolean inCombat, boolean nearVoid) {
        return nearVoid
            || (inCombat && health <= TOTEM_EQUIP_HEALTH_THRESHOLD)
            || health <= TOTEM_EQUIP_HEALTH_THRESHOLD / 2.0D;
    }

    String emitCode(boolean equip, boolean nearVoid) {
        { String __r = emitCode(equip, nearVoid, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(boolean equip, boolean nearVoid, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:totem:equip=" + equip
            + ":near_void=" + nearVoid
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + totemMode(normalizedContext, equip, nearVoid)
            + ":focus=" + totemFocus(normalizedContext, nearVoid);
    }

    private String totemMode(String context, boolean equip, boolean nearVoid) {
        if (nearVoid || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (equip && containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return equip ? "equip" : "hold";
    }

    private String totemFocus(String context, boolean nearVoid) {
        if (nearVoid) {
            return "void";
        }
        if (containsAny(context, "hostile", "raid", "warden", "phantom")) {
            return "combat";
        }
        return "totem";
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
