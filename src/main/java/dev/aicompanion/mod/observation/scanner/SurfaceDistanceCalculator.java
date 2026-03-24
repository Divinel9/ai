package dev.aicompanion.mod.observation.scanner;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

public final class SurfaceDistanceCalculator {
    public static final int MAX_SURFACE_SEARCH = 128;
    private static final int DEFAULT_SURFACE_Y = 64;

    public int calculateSurfaceDistance(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        return calculateSurfaceDistance(surfaceY, pos.getY());
    }

    static int calculateSurfaceDistance(int surfaceY, int y) {
        return Math.max(0, Math.min(MAX_SURFACE_SEARCH, surfaceY - y));
    }

    public int getDepthFromSurface(int currentY, int surfaceY) {
        return Math.max(0, surfaceY - currentY);
    }

    public int getSurfaceY(BlockPos pos) {
        if (pos == null) {
            return DEFAULT_SURFACE_Y;
        }
        return Math.max(DEFAULT_SURFACE_Y, pos.getY());
    }

    public boolean isUnderground(int currentY, int surfaceY) {
        return currentY < surfaceY;
    }

    public int getReturnDistance(BlockPos current, int surfaceY) {
        if (current == null) {
            return 0;
        }
        return getDepthFromSurface(current.getY(), surfaceY);
    }

    public String classifyDepth(int distance) {
        int safeDistance = Math.max(0, distance);
        if (safeDistance >= 48) {
            return "deep";
        }
        if (safeDistance >= 16) {
            return "mid";
        }
        return "shallow";
    }

    public String summarize(ServerWorld world, BlockPos pos) {
        int distance = calculateSurfaceDistance(world, pos);
        return "observation:surface_distance:value=" + distance + ":class=" + classifyDepth(distance);
    }
}
