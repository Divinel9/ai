package dev.aicompanion.mod.gather;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingFloodDetector {
    static final int FLOOD_DAMAGE_THRESHOLD = 3;

    boolean detectFlood(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world) {
        if (fieldMin == null || fieldMax == null || world == null) {
            return false;
        }
        int floodedBlocks = 0;
        for (BlockPos pos : BlockPos.iterate(fieldMin, fieldMax)) {
            BlockState state = world.getBlockState(pos);
            if (state.isOf(Blocks.WATER)) {
                floodedBlocks++;
                if (floodedBlocks >= FLOOD_DAMAGE_THRESHOLD) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean detectFlood(int floodedBlocks) {
        return floodedBlocks >= FLOOD_DAMAGE_THRESHOLD;
    }

    String emitCode(boolean flooded) {
        return "farm:flood:detected=" + flooded;
    }
}
