package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MultitaskSystemIntegratorTest {
    @Test
    void testAllSubsystemsTicked() {
        MultitaskSystemIntegrator integrator = new MultitaskSystemIntegrator();
        integrator.tick(null, null, 20L);
        assertEquals(1L, integrator.tickCount());
    }
}
