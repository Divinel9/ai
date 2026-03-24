package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityLightningRodPlannerTest {
    @Test
    void testPlanPlacement() {
        UtilityLightningRodPlanner planner = new UtilityLightningRodPlanner();
        assertEquals("utility:lightning_rod:pos=8,66,0:range=32", planner.planPlacement(BlockPos.ORIGIN, 8));
    }
}
