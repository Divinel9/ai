package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class UtilityLodestoneWaypoint {
    static final int WAYPOINT_MAX = 16;

    private final Map<String, BlockPos> waypoints = new LinkedHashMap<>();

    void registerWaypoint(String name, BlockPos pos) {
        String normalized = normalize(name);
        if (this.waypoints.size() >= WAYPOINT_MAX && !this.waypoints.containsKey(normalized)) {
            return;
        }
        this.waypoints.put(normalized, pos == null ? BlockPos.ORIGIN : pos);
    }

    String navigateTo(String waypointName) {
        BlockPos pos = this.waypoints.getOrDefault(normalize(waypointName), BlockPos.ORIGIN);
        return "utility:lodestone:waypoint=" + normalize(waypointName) + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "home" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
