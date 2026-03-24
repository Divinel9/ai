package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;

final class FluidFlowTrackerTest {
    @Test
    void testLavaFlowDirectionTracked() {
        FluidFlowTracker.FluidFlow flow = FluidFlowTracker.sample("lava", Direction.SOUTH, new BlockPos(1, 64, 1));
        assertEquals(Direction.SOUTH, flow.direction());
        assertEquals("lava", flow.fluidType());
    }
}
