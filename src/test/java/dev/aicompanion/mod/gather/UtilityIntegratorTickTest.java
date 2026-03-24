package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityIntegratorTickTest {
    @Test
    void testTick() {
        UtilityIntegratorTick integratorTick = new UtilityIntegratorTick();
        assertEquals("utility:integrator:tick=40:active=true:world=no_world", integratorTick.tick(40L, null));
    }
}
