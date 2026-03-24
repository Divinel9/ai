package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityReturnNavigator {
    static final int RETURN_TRACK_TOLERANCE = 6;

    String navigate(BlockPos current, BlockPos target) {
        return "utility:return_navigate:direction=" + getDirection(current, target)
            + ":distance=" + estimateTime(getDistance(current, target), 1.0D);
    }

    String getDirection(BlockPos from, BlockPos to) {
        BlockPos source = from == null ? BlockPos.ORIGIN : from;
        BlockPos target = to == null ? BlockPos.ORIGIN : to;
        int dx = target.getX() - source.getX();
        int dz = target.getZ() - source.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? "east" : "west";
        }
        return dz >= 0 ? "south" : "north";
    }

    int estimateTime(int distance, double speed) {
        if (speed <= 0.0D) {
            return Math.max(0, distance);
        }
        return (int) Math.ceil(Math.max(0, distance) / speed);
    }

    boolean isOnTrack(BlockPos current, BlockPos target, int tolerance) {
        return getDistance(current, target) <= Math.max(0, tolerance);
    }

    String emitCode(String direction, int distance) {
        return "utility:return:direction=" + (direction == null || direction.isBlank() ? "unknown" : direction)
            + ":distance=" + Math.max(0, distance);
    }

    String emitCode(BlockPos from, BlockPos to) {
        BlockPos source = from == null ? BlockPos.ORIGIN : from;
        BlockPos target = to == null ? BlockPos.ORIGIN : to;
        return "utility:return:from=" + source.getX() + "," + source.getY() + "," + source.getZ()
            + ":to=" + target.getX() + "," + target.getY() + "," + target.getZ();
    }

    String emitCode(BlockPos from, BlockPos to, String action, int failureCount, String context) {
        BlockPos source = from == null ? BlockPos.ORIGIN : from;
        BlockPos target = to == null ? BlockPos.ORIGIN : to;
        String normalizedAction = normalize(action);
        String normalizedContext = normalize(context);
        int distance = getDistance(source, target);
        return "utility:return:from=" + source.getX() + "," + source.getY() + "," + source.getZ()
            + ":to=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":direction=" + getDirection(source, target)
            + ":distance=" + distance
            + ":eta=" + estimateTime(distance, 1.0D)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + returnMode(normalizedAction, normalizedContext)
            + ":track=" + isOnTrack(source, target, Math.max(RETURN_TRACK_TOLERANCE, Math.max(0, failureCount) * RETURN_TRACK_TOLERANCE));
    }

    private String returnMode(String action, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "retreat";
        }
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            return "restock";
        }
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "furnace", "smelt")) {
            return "resupply";
        }
        if ("ring_bell".equals(action) || "toggle_block".equals(action) || "play_jukebox".equals(action)) {
            return "poi_return";
        }
        return "steady";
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

    private int getDistance(BlockPos from, BlockPos to) {
        BlockPos source = from == null ? BlockPos.ORIGIN : from;
        BlockPos target = to == null ? BlockPos.ORIGIN : to;
        return (int) Math.round(Math.sqrt(source.getSquaredDistance(target)));
    }
}
