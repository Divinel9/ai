package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityLightingPlannerTest {
    @Test
    void testPlanLighting() {
        UtilityLightingPlanner planner = new UtilityLightingPlanner();
        assertEquals("utility:lighting:type=lantern:count=4:level=15", planner.planLighting(BlockPos.ORIGIN, new BlockPos(7, 64, 7), "lantern"));
    }
}
