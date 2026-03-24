package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalSkeletonDodge {
    static final double SKELETON_ARROW_RANGE = 15.0D;
    static final double COVER_SEARCH_RADIUS = 8.0D;

    String planDodge(BlockPos skeletonPos, BlockPos companionPos, boolean hasShield) {
        { String __r = planDodge(skeletonPos, companionPos, hasShield, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planDodge(BlockPos skeletonPos, BlockPos companionPos, boolean hasShield, String context, int failureCount) {
        BlockPos safeSkeletonPos = skeletonPos == null ? BlockPos.ORIGIN : skeletonPos;
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        double dx = safeSkeletonPos.getX() - safeCompanionPos.getX();
        double dz = safeSkeletonPos.getZ() - safeCompanionPos.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        String action = hasShield ? "block" : (distance <= SKELETON_ARROW_RANGE ? "strafe" : "advance");
        String normalizedContext = normalize(context);
        return "survival:skeleton:distance="
            + Math.round(distance * 10.0D) / 10.0D
            + ":action="
            + action
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + skeletonMode(normalizedContext, action)
            + ":focus="
            + skeletonFocus(normalizedContext, hasShield);
    }

    private String skeletonMode(String context, String action) {
        if ("block".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "strafe".equals(action) ? "dodge" : "advance";
    }

    private String skeletonFocus(String context, boolean hasShield) {
        if (hasShield) {
            return "shield";
        }
        if (containsAny(context, "arrow", "skeleton", "stray")) {
            return "projectile";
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
