package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeProfitLossTrackerTest {
    @Test
    void testGetNetProfit() {
        TradeProfitLossTracker tracker = new TradeProfitLossTracker();
        tracker.recordTransaction("sell", 20);
        tracker.recordTransaction("buy", 8);

        assertEquals(12, tracker.getNetProfit());
        assertEquals("trade:profit_loss:income=20:expense=8:net=12", tracker.emitCode());
    }
}
