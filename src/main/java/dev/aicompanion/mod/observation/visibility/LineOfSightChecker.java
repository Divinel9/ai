package dev.aicompanion.mod.observation.visibility;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class LineOfSightChecker {
    public boolean hasLineOfSight(BlockPos from, BlockPos to, ServerWorld world) {
        if (from == null || to == null || world == null) {
            return false;
        }
        int steps = Math.max(1, Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ())));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            BlockPos sample = BlockPos.ofFloored(
                from.getX() + (to.getX() - from.getX()) * t,
                from.getY() + (to.getY() - from.getY()) * t,
                from.getZ() + (to.getZ() - from.getZ()) * t
            );
            BlockState state = world.getBlockState(sample);
            if (!state.isAir()) {
                return false;
            }
        }
        return true;
    }
}
