package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeBulkStrategyTest {
    @Test
    void testPlanBulkPurchase() {
        TradeBulkStrategy strategy = new TradeBulkStrategy();

        assertEquals("trade:bulk:steps=2:count=24", strategy.emitCode(strategy.planBulkPurchase("bread", 24, 24)));
    }
}
