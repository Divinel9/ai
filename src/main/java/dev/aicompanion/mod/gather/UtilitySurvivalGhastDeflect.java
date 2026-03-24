package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalGhastDeflect {
    static final double GHAST_FIREBALL_SPEED = 1.0D;

    String planGhastDeflect(BlockPos ghastPos, BlockPos fireballPos, BlockPos companionPos) {
        { String __r = planGhastDeflect(ghastPos, fireballPos, companionPos, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planGhastDeflect(BlockPos ghastPos, BlockPos fireballPos, BlockPos companionPos, String context, int failureCount) {
        BlockPos safeGhastPos = ghastPos == null ? BlockPos.ORIGIN : ghastPos;
        BlockPos safeFireballPos = fireballPos == null ? BlockPos.ORIGIN : fireballPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeFireballPos.getX() - safeCompanionPos.getX();
        double dz = safeFireballPos.getZ() - safeCompanionPos.getZ();
        double fireballDistance = Math.sqrt(dx * dx + dz * dz);
        String normalizedContext = normalize(context);
        return "survival:ghast:deflect_at=" + round(fireballDistance / GHAST_FIREBALL_SPEED)
            + ":ghast=" + safeGhastPos.getX() + "," + safeGhastPos.getY() + "," + safeGhastPos.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + ghastMode(normalizedContext)
            + ":focus=" + ghastFocus(normalizedContext);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String ghastMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "deflect";
    }

    private String ghastFocus(String context) {
        if (containsAny(context, "nether", "fireball", "ghast")) {
            return "projectile";
        }
        return "timing";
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
