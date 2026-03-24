package dev.aicompanion.mod.gather;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingGreenhouseDetector {
    static final int GREENHOUSE_SCAN_HEIGHT = 8;
    private static final int MIN_GLASS_BLOCKS = 4;

    boolean detectGreenhouse(BlockPos fieldCenter, ServerWorld world) {
        if (fieldCenter == null || world == null) {
            return false;
        }
        int glassBlocks = 0;
        int solidRoofBlocks = 0;
        for (int offset = 2; offset <= GREENHOUSE_SCAN_HEIGHT; offset++) {
            BlockState state = world.getBlockState(fieldCenter.up(offset));
            if (state.isOf(Blocks.GLASS) || state.isOf(Blocks.GLASS_PANE)) {
                glassBlocks++;
            } else if (!state.isAir()) {
                solidRoofBlocks++;
            }
        }
        return detectGreenhouse(glassBlocks, solidRoofBlocks);
    }

    boolean detectGreenhouse(int glassBlocks, int solidRoofBlocks) {
        return glassBlocks >= MIN_GLASS_BLOCKS && solidRoofBlocks <= 1;
    }
}
