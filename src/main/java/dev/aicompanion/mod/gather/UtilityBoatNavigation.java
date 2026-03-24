package dev.aicompanion.mod.gather;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilityBoatNavigation {
    static final int BOAT_SPEED_BLOCKS_PER_SECOND = 8;

    String planBoatRoute(BlockPos start, BlockPos end, ServerWorld world) {
        BlockPos origin = start == null ? BlockPos.ORIGIN : start;
        BlockPos target = end == null ? BlockPos.ORIGIN : end;
        int distance = origin.getManhattanDistance(target);
        return "utility:boat:from="
            + origin.getX() + "," + origin.getY() + "," + origin.getZ()
            + ":to="
            + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":distance=" + distance
            + ":speed=" + BOAT_SPEED_BLOCKS_PER_SECOND;
    }

    String planBoatRoute(BlockPos start, BlockPos end, ServerWorld world, String context, int failureCount) {
        BlockPos origin = start == null ? BlockPos.ORIGIN : start;
        BlockPos target = end == null ? BlockPos.ORIGIN : end;
        int distance = origin.getManhattanDistance(target);
        String normalizedContext = normalize(context);
        return "utility:boat:from="
            + origin.getX() + "," + origin.getY() + "," + origin.getZ()
            + ":to="
            + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":distance="
            + distance
            + ":speed="
            + BOAT_SPEED_BLOCKS_PER_SECOND
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + navigationMode(normalizedContext)
            + ":focus="
            + navigationFocus(normalizedContext);
    }

    private String navigationMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "evacuate";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "reroute";
        }
        return "sail";
    }

    private String navigationFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "return";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "supply";
        }
        return "transport";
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
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
