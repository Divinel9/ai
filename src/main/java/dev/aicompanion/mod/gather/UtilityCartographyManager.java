package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityCartographyManager {
    static final int MAP_ZOOM_MAX = 4;
    static final int MAP_CLONE_PAPER_COST = 1;
    static final int MAP_LOCK_GLASS_PANE_COST = 1;

    record MapCreationPlan(BlockPos center, int zoomLevel, String action) {}

    MapCreationPlan planMapCreation(BlockPos center, int zoomLevel) {
        BlockPos origin = center == null ? BlockPos.ORIGIN : center;
        int normalizedZoom = Math.max(0, Math.min(MAP_ZOOM_MAX, zoomLevel));
        String action = normalizedZoom == MAP_ZOOM_MAX ? "lock" : "expand";
        return new MapCreationPlan(origin, normalizedZoom, action);
    }

    int getScale(int zoomLevel) {
        int normalizedZoom = Math.max(0, Math.min(MAP_ZOOM_MAX, zoomLevel));
        return 1 << normalizedZoom;
    }

    boolean shouldLockMap(int zoomLevel, boolean fullyExplored) {
        return fullyExplored || Math.max(0, zoomLevel) >= MAP_ZOOM_MAX;
    }

    int materialCost(String action) {
        String normalized = action == null ? "" : action;
        if ("lock".equals(normalized)) {
            return MAP_LOCK_GLASS_PANE_COST;
        }
        return MAP_CLONE_PAPER_COST;
    }

    String emitCode(MapCreationPlan plan) {
        MapCreationPlan safePlan = plan == null ? new MapCreationPlan(BlockPos.ORIGIN, 0, "expand") : plan;
        BlockPos center = safePlan.center();
        return "utility:cartography:center=" + center.getX() + "," + center.getY() + "," + center.getZ()
            + ":zoom=" + safePlan.zoomLevel() + ":action=" + safePlan.action();
    }

    String emitCode(MapCreationPlan plan, String context, int failureCount) {
        MapCreationPlan safePlan = plan == null ? new MapCreationPlan(BlockPos.ORIGIN, 0, "expand") : plan;
        BlockPos center = safePlan.center();
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(java.util.Locale.ROOT);
        return "utility:cartography:center="
            + center.getX()
            + ","
            + center.getY()
            + ","
            + center.getZ()
            + ":zoom="
            + safePlan.zoomLevel()
            + ":action="
            + safePlan.action()
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + cartographyMode(safePlan.action(), normalizedContext)
            + ":focus="
            + cartographyFocus(normalizedContext);
    }

    private String cartographyMode(String action, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "reroute";
        }
        return "lock".equals(action) ? "lock" : "expand";
    }

    private String cartographyFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "return";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "mapping";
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
}
