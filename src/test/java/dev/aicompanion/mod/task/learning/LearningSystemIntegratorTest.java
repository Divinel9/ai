package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LearningSystemIntegratorTest {
    @Test
    void testAllSubsystemsTicked() {
        LearningSystemIntegrator integrator = new LearningSystemIntegrator();

        integrator.tick(null, null, 100L);
        integrator.tick(null, null, 150L);
        integrator.tick(null, null, 250L);

        assertEquals(3, integrator.tickCount());
        assertTrue(integrator.statusCode().startsWith("learning:integrator:tick=250"));
        assertTrue(integrator.integrateTaskResult("mine_iron", true, 260L).contains("action=mine_iron"));
    }
}
