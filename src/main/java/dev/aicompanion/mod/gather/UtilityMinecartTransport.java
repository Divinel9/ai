package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class UtilityMinecartTransport {
    static final int RAIL_POWERED_INTERVAL = 8;

    String planMinecartRoute(BlockPos start, BlockPos end, List<BlockPos> waypoints) {
        BlockPos origin = start == null ? BlockPos.ORIGIN : start;
        BlockPos target = end == null ? BlockPos.ORIGIN : end;
        int count = waypoints == null ? 0 : waypoints.size();
        return "utility:minecart:from="
            + origin.getX() + "," + origin.getY() + "," + origin.getZ()
            + ":to="
            + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":waypoints=" + count
            + ":powered=" + RAIL_POWERED_INTERVAL;
    }

    String planMinecartRoute(BlockPos start, BlockPos end, List<BlockPos> waypoints, String context, int failureCount) {
        BlockPos origin = start == null ? BlockPos.ORIGIN : start;
        BlockPos target = end == null ? BlockPos.ORIGIN : end;
        int count = waypoints == null ? 0 : waypoints.size();
        String normalizedContext = normalize(context);
        return "utility:minecart:from="
            + origin.getX() + "," + origin.getY() + "," + origin.getZ()
            + ":to="
            + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":waypoints="
            + count
            + ":powered="
            + RAIL_POWERED_INTERVAL
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + transportMode(normalizedContext)
            + ":focus="
            + transportFocus(normalizedContext);
    }

    private String transportMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "evacuate";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "reroute";
        }
        return "route";
    }

    private String transportFocus(String context) {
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
