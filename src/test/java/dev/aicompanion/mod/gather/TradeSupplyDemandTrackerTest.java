package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeSupplyDemandTrackerTest {
    @Test
    void testTrackSupplyDemand() {
        TradeSupplyDemandTracker tracker = new TradeSupplyDemandTracker();
        tracker.trackSupply("bread", 12);
        tracker.trackDemand("bread", 7);

        assertEquals("trade:supply_demand:item=bread:supply=12:demand=7", tracker.emitCode("bread"));
    }
}
