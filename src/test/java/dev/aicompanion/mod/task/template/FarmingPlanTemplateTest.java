package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingPlanTemplateTest {
    @Test
    void testWheatFarmPlan() {
        assertEquals(4, new FarmingPlanTemplate().createFarmingPlan("wheat", BlockPos.ORIGIN, null).nodes().size());
    }
}
