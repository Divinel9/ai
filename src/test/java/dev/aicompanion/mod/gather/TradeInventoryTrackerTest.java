package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeInventoryTrackerTest {
    @Test
    void testPrepareInventory() {
        TradeInventoryTracker tracker = new TradeInventoryTracker();

        assertEquals("trade:inventory_prep:target=bread:quantity=128:slots=2", tracker.emitPrepCode(tracker.prepareInventory("bread", 128)));
    }
}
