package dev.aicompanion.mod.gather.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ItemFrequencyTrackerTest {
    @Test
    void recordsItemFrequencyByCanonicalId() {
        ItemFrequencyTracker tracker = new ItemFrequencyTracker();

        for (int i = 0; i < 10; i++) {
            tracker.recordCollection("minecraft:iron");
        }

        assertEquals(10, tracker.getFrequency("iron"));
    }
}
