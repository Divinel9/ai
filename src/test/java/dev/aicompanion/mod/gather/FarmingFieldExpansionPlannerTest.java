package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingFieldExpansionPlannerTest {
    @Test
    void testPlanExpansion() {
        FarmingFieldExpansionPlanner planner = new FarmingFieldExpansionPlanner();
        FarmingFieldExpansionPlanner.ExpansionPlan plan = planner.planExpansion(64, true, false, false, true);

        assertEquals("east", plan.direction());
        assertEquals(16, plan.blocks());
        assertTrue(plan.feasible());
        assertEquals("farm:expand:direction=east:blocks=16:feasible=true", planner.emitCode(plan));
    }
}
