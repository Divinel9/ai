package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeBatchOptimizerTest {
    @Test
    void testCalculateBulkTrade() {
        TradeBatchOptimizer optimizer = new TradeBatchOptimizer();

        TradeBatchOptimizer.BulkTradePlan plan = optimizer.calculateBulkTrade("bread", 32, 2);

        assertEquals("trade:bulk_calc:item=bread:quantity=32:total=62:discount=2", optimizer.emitBulkCode(plan));
    }
}
