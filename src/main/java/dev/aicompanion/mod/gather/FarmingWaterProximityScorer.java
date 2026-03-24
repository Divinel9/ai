package dev.aicompanion.mod.gather;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingWaterProximityScorer {
    static final int WATER_PROXIMITY_OPTIMAL_DISTANCE = 4;

    int scoreWaterProximity(BlockPos pos, ServerWorld world, int radius) {
        if (pos == null || world == null) {
            return 0;
        }
        int bestDistance = Integer.MAX_VALUE;
        int scanRadius = Math.max(1, radius);
        for (BlockPos cursor : BlockPos.iterate(pos.add(-scanRadius, -1, -scanRadius), pos.add(scanRadius, 1, scanRadius))) {
            if (!world.getFluidState(cursor).isEmpty()) {
                bestDistance = Math.min(bestDistance, manhattan2d(pos, cursor));
            }
        }
        return scoreDistance(bestDistance == Integer.MAX_VALUE ? scanRadius + WATER_PROXIMITY_OPTIMAL_DISTANCE : bestDistance);
    }

    int scoreDistance(int distance) {
        int normalized = Math.max(0, distance);
        if (normalized <= WATER_PROXIMITY_OPTIMAL_DISTANCE) {
            return 100;
        }
        return Math.max(0, 100 - (normalized - WATER_PROXIMITY_OPTIMAL_DISTANCE) * 12);
    }

    private int manhattan2d(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getZ() - b.getZ());
    }
}
