package dev.aicompanion.mod.gather;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalWaterSupplyChecker {
    static final int WATER_BLOCKS_PER_PEN = 1;

    boolean checkWaterSupply(BlockPos penMin, BlockPos penMax, ServerWorld world) {
        return countWaterBlocks(penMin, penMax, world) >= WATER_BLOCKS_PER_PEN;
    }

    int countWaterBlocks(BlockPos penMin, BlockPos penMax, ServerWorld world) {
        if (penMin == null || penMax == null || world == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(penMin, penMax)) {
            BlockState state = world.getBlockState(pos);
            if (state != null && state.isOf(Blocks.WATER)) {
                count++;
            }
        }
        return count;
    }

    String emitCode(int waterBlocks, boolean hasSupply) {
        return "animal:water_supply:blocks=" + Math.max(0, waterBlocks) + ":ok=" + hasSupply;
    }
}
