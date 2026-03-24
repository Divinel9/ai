package dev.aicompanion.mod.observation.resource;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import org.junit.jupiter.api.Test;

final class CropGrowthObserverTest {
    @Test
    void testMatureWheatDetected() {
        BlockState wheat = Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE, 7);
        var status = CropGrowthObserver.createStatus(wheat, net.minecraft.util.math.BlockPos.ORIGIN);
        assertTrue(status.isPresent());
        assertTrue(status.get().mature());
    }
}
