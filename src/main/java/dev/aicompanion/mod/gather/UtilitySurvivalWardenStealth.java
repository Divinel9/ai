package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalWardenStealth {
    static final double WARDEN_DETECTION_RANGE = 24.0D;
    static final double SNEAK_SPEED = 0.3D;

    String activateStealthMode(BlockPos wardenPos, BlockPos companionPos) {
        BlockPos safeWardenPos = wardenPos == null ? BlockPos.ORIGIN : wardenPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeWardenPos.getX() - safeCompanionPos.getX();
        double dz = safeWardenPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String action = distance <= WARDEN_DETECTION_RANGE ? "crouch_freeze" : "quiet_move";
        return "survival:warden:distance=" + round(distance) + ":action=" + action;
    }

    String activateStealthMode(BlockPos wardenPos, BlockPos companionPos, String context, int failureCount) {
        BlockPos safeWardenPos = wardenPos == null ? BlockPos.ORIGIN : wardenPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeWardenPos.getX() - safeCompanionPos.getX();
        double dz = safeWardenPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String action = distance <= WARDEN_DETECTION_RANGE ? "crouch_freeze" : "quiet_move";
        String normalizedContext = normalize(context);
        return "survival:warden:distance="
            + round(distance)
            + ":action="
            + action
            + ":speed="
            + SNEAK_SPEED
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + threatMode(normalizedContext, action)
            + ":focus="
            + threatFocus(normalizedContext, distance);
    }

    private double round(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private String threatMode(String context, String action) {
        if ("crouch_freeze".equals(action) || containsAny(context, "critical", "unsafe", "danger", "warden")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "stealth";
    }

    private String threatFocus(String context, double distance) {
        if (distance <= WARDEN_DETECTION_RANGE) {
            return "silence";
        }
        if (containsAny(context, "sonic", "deep_dark", "sculk")) {
            return "stealth";
        }
        return "spacing";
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
