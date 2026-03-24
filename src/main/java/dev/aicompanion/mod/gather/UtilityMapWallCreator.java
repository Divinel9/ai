package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityMapWallCreator {
    static final int MAP_WALL_MAX_SIZE = 16;

    String planMapWall(int rows, int cols, BlockPos wallStart) {
        BlockPos start = wallStart == null ? BlockPos.ORIGIN : wallStart;
        int safeRows = Math.min(MAP_WALL_MAX_SIZE, Math.max(1, rows));
        int safeCols = Math.min(MAP_WALL_MAX_SIZE, Math.max(1, cols));
        return "utility:map_wall:rows=" + safeRows + ":cols=" + safeCols + ":start=" + start.getX() + "," + start.getY() + "," + start.getZ();
    }
}
