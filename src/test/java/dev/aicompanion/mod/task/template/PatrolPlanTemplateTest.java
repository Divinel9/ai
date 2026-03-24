package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PatrolPlanTemplateTest {
    @Test
    void testPatrolWithWaypoints() {
        assertEquals(2, new PatrolPlanTemplate().createPatrolPlan(List.of(BlockPos.ORIGIN, BlockPos.ORIGIN.add(1, 0, 0)), 1).nodes().size());
    }
}
