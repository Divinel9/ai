package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class BaseImprovementPlanTemplateTest {
    @Test
    void testLightingImprovementIncluded() {
        assertEquals("LIGHT_AREA", new BaseImprovementPlanTemplate().createImprovementPlan(BlockPos.ORIGIN, null, null).nodes().getFirst().actionId());
    }
}
