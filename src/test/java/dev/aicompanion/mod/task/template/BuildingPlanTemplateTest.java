package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class BuildingPlanTemplateTest {
    @Test
    void testHousePlanCreated() {
        assertEquals(4, new BuildingPlanTemplate().createBuildPlan("house", BlockPos.ORIGIN, null).nodes().size());
    }
}
