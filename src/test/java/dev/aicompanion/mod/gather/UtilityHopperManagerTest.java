package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityHopperManagerTest {
    @Test
    void testDesignPipeline() {
        UtilityHopperManager manager = new UtilityHopperManager();
        assertEquals("utility:hopper_pipeline:from=0,0,0:to=5,64,5:length=10:speed=8", manager.designPipeline(BlockPos.ORIGIN, new BlockPos(5, 64, 5), 10));
    }
}
