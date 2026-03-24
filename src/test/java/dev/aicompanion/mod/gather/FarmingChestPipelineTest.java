package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingChestPipelineTest {
    @Test
    void testBuildPipeline() {
        FarmingChestPipeline pipeline = new FarmingChestPipeline();
        FarmingChestPipeline.PipelinePlan plan = pipeline.buildPipeline(new BlockPos(0, 64, 0), new BlockPos(8, 64, 8));

        assertEquals(16, plan.distance());
        assertTrue(plan.feasible());
        assertEquals("farm:chest_pipeline:distance=16:feasible=true:steps=4", pipeline.emitCode(plan));
    }
}
