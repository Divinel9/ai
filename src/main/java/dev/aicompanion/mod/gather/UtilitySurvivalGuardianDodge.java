package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalGuardianDodge {
    static final double GUARDIAN_LASER_RANGE = 15.0D;

    String planGuardianDodge(BlockPos guardianPos, BlockPos companionPos, boolean isUnderwater) {
        { String __r = planGuardianDodge(guardianPos, companionPos, isUnderwater, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planGuardianDodge(BlockPos guardianPos, BlockPos companionPos, boolean isUnderwater, String context, int failureCount) {
        BlockPos safeGuardianPos = guardianPos == null ? BlockPos.ORIGIN : guardianPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeGuardianPos.getX() - safeCompanionPos.getX();
        double dz = safeGuardianPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String action = isUnderwater && distance <= GUARDIAN_LASER_RANGE ? "break_sight" : "strafe";
        String normalizedContext = normalize(context);
        return "survival:guardian:distance=" + round(distance)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + guardianMode(normalizedContext, action)
            + ":focus=" + guardianFocus(normalizedContext, isUnderwater);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String guardianMode(String context, String action) {
        if ("break_sight".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "dodge";
    }

    private String guardianFocus(String context, boolean underwater) {
        if (underwater) {
            return "water";
        }
        if (containsAny(context, "guardian", "ocean", "laser")) {
            return "vision";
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
