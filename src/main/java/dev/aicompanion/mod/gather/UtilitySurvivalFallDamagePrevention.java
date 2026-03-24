package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalFallDamagePrevention {
    static final double FALL_SAFE_HEIGHT = 3.0D;

    String preventFallDamage(double fallDistance, boolean hasWaterBucket, boolean hasFeatherFalling) {
        { String __r = preventFallDamage(fallDistance, hasWaterBucket, hasFeatherFalling, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String preventFallDamage(double fallDistance, boolean hasWaterBucket, boolean hasFeatherFalling, String context, int failureCount) {
        double safeFallDistance = Math.max(0.0D, fallDistance);
        String action;
        if (safeFallDistance <= FALL_SAFE_HEIGHT) {
            action = "none";
        } else if (hasWaterBucket) {
            action = "mlg_water";
        } else if (hasFeatherFalling) {
            action = "brace";
        } else {
            action = "retreat";
        }
        String normalizedContext = normalize(context);
        return "survival:fall_damage:distance=" + Math.round(safeFallDistance)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + fallMode(normalizedContext, safeFallDistance)
            + ":focus=" + fallFocus(normalizedContext, hasWaterBucket, hasFeatherFalling);
    }

    private String fallMode(String context, double fallDistance) {
        if (fallDistance > FALL_SAFE_HEIGHT || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String fallFocus(String context, boolean hasWaterBucket, boolean hasFeatherFalling) {
        if (hasWaterBucket) {
            return "water";
        }
        if (hasFeatherFalling) {
            return "armor";
        }
        if (containsAny(context, "fall", "void")) {
            return "fall";
        }
        return "landing";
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
