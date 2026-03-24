package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalVoidPrevention {
    static final double VOID_WARNING_Y = 5.0D;

    String preventVoidDeath(double yPos, boolean hasEnderPearl) {
        { String __r = preventVoidDeath(yPos, hasEnderPearl, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String preventVoidDeath(double yPos, boolean hasEnderPearl, String context, int failureCount) {
        double safeY = Math.max(-64.0D, yPos);
        String action = safeY <= VOID_WARNING_Y ? (hasEnderPearl ? "pearl" : "panic_build") : "monitor";
        String normalizedContext = normalize(context);
        return "survival:void:y=" + Math.round(safeY)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + voidMode(normalizedContext, action, safeY)
            + ":focus=" + voidFocus(normalizedContext, hasEnderPearl);
    }

    private String voidMode(String context, String action, double yPos) {
        if (yPos <= VOID_WARNING_Y || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor".equals(action) ? "monitor" : "escape";
    }

    private String voidFocus(String context, boolean hasEnderPearl) {
        if (hasEnderPearl) {
            return "mobility";
        }
        if (containsAny(context, "void", "ender", "fall")) {
            return "void";
        }
        return "build";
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
