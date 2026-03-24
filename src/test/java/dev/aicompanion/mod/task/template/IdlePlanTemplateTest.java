package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class IdlePlanTemplateTest {
    @Test
    void testIdlePlanCreated() {
        assertEquals(3, new IdlePlanTemplate().createIdlePlan(null, null).nodes().size());
    }
}
