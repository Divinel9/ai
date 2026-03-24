package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PlayerInventoryTrackerTest {
    @Test
    void testItemConsumedDetected() {
        PlayerInventoryTracker.InventoryDelta delta = PlayerInventoryTracker.trackChanges("3xbread, 1xapple", "2xbread, 1xapple");
        assertTrue(delta.consumed());
    }
}
