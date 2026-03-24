package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeNegotiationSimulatorTest {
    @Test
    void testSimulateNegotiation() {
        TradeNegotiationSimulator simulator = new TradeNegotiationSimulator();

        assertEquals(14, simulator.simulateNegotiation("hero", "mending", 20));
        assertEquals("trade:negotiation:villager=hero:item=mending:price=14", simulator.emitCode("hero", "mending", 14));
    }
}
