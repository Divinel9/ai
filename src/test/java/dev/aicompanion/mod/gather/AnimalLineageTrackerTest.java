package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalLineageTrackerTest {
    @Test
    void testRecordBreeding() {
        AnimalLineageTracker tracker = new AnimalLineageTracker();

        tracker.recordBreeding("cow_a", "cow_b", "calf_1");

        assertEquals(2, tracker.getLineage("calf_1").size());
        assertEquals("cow_a", tracker.getLineage("calf_1").get(0));
    }
}
