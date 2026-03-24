package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeIntegratorTickTest {
    @Test
    void testTick() {
        TradeIntegratorTick integratorTick = new TradeIntegratorTick();

        assertEquals("trade:integrator:tick=40:active=true:world=no_world", integratorTick.tick(40L, null));
    }
}
