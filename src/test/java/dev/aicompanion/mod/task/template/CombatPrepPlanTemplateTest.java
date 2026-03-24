package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatPrepPlanTemplateTest {
    @Test
    void testWitherPrepPlan() {
        assertEquals(4, new CombatPrepPlanTemplate().createCombatPrepPlan("wither", null).nodes().size());
    }
}
