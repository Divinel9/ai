package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MiningPlanTemplateTest {
    @Test
    void testIronMiningPlan() {
        assertEquals(4, new MiningPlanTemplate().createMiningPlan("iron", 16, null).nodes().size());
    }
}
