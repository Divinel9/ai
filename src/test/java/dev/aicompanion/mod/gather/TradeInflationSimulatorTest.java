package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeInflationSimulatorTest {
    @Test
    void testSimulateInflation() {
        TradeInflationSimulator simulator = new TradeInflationSimulator();

        assertEquals("trade:inflation:rate=0.0020", simulator.emitCode(simulator.simulateInflation(1000, 200)));
    }
}
