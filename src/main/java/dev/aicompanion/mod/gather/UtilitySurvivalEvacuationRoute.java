package dev.aicompanion.mod.gather;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalEvacuationRoute {
    static final int EVACUATION_MAX_DISTANCE = 128;

    String planEvacuationRoute(BlockPos currentPos, BlockPos safePos, ServerWorld world) {
        { String __r = planEvacuationRoute(currentPos, safePos, world, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planEvacuationRoute(BlockPos currentPos, BlockPos safePos, ServerWorld world, String context, int failureCount) {
        BlockPos safeCurrentPos = currentPos == null ? BlockPos.ORIGIN : currentPos;
        BlockPos safeTargetPos = safePos == null ? safeCurrentPos : safePos;
        int distance = Math.abs(safeCurrentPos.getX() - safeTargetPos.getX()) + Math.abs(safeCurrentPos.getZ() - safeTargetPos.getZ());
        String normalizedContext = normalize(context);
        return "survival:evacuation:distance=" + Math.min(EVACUATION_MAX_DISTANCE, distance)
            + ":target=" + safeTargetPos.getX() + "," + safeTargetPos.getY() + "," + safeTargetPos.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + routeMode(normalizedContext, distance)
            + ":focus=" + routeFocus(normalizedContext);
    }

    private String routeMode(String context, int distance) {
        if (distance >= EVACUATION_MAX_DISTANCE / 2 || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "route";
    }

    private String routeFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "shelter";
        }
        if (containsAny(context, "hostile", "raid", "warden", "phantom")) {
            return "escape";
        }
        return "evac";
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
