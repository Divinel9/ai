package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalEnderPearl {
    static final double ENDER_PEARL_EMERGENCY_HEALTH = 4.0D;

    boolean shouldUseEnderPearl(double health, boolean isTrapped, boolean isFalling) {
        return isFalling || isTrapped || health <= ENDER_PEARL_EMERGENCY_HEALTH;
    }

    String emitCode(boolean use, boolean isTrapped, boolean isFalling) {
        { String __r = emitCode(use, isTrapped, isFalling, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(boolean use, boolean isTrapped, boolean isFalling, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:ender_pearl:use=" + use
            + ":trapped=" + isTrapped
            + ":falling=" + isFalling
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + pearlMode(normalizedContext, use, isTrapped, isFalling)
            + ":focus=" + pearlFocus(normalizedContext, isTrapped, isFalling);
    }

    private String pearlMode(String context, boolean use, boolean isTrapped, boolean isFalling) {
        if ((use && (isTrapped || isFalling)) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return use ? "escape" : "hold";
    }

    private String pearlFocus(String context, boolean isTrapped, boolean isFalling) {
        if (isFalling) {
            return "fall";
        }
        if (isTrapped || containsAny(context, "suffocation", "escape")) {
            return "escape";
        }
        return "mobility";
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
