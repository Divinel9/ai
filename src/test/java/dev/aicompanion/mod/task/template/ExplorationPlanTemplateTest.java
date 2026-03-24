package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ExplorationPlanTemplateTest {
    @Test
    void testExplorationPlanCoversArea() {
        assertTrue(new ExplorationPlanTemplate().createExplorationPlan(BlockPos.ORIGIN, 32, null).nodes().size() >= 4);
    }
}
