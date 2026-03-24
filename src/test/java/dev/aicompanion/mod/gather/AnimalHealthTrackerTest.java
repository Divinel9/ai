package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalHealthTrackerTest {
    @Test
    void testCalculateHealthScore() {
        AnimalHealthTracker tracker = new AnimalHealthTracker();

        assertEquals(95, tracker.calculateHealthScore("cow-1", 18.0F, 20.0F, true));
        assertEquals(15, tracker.calculateHealthScore("", 5.0F, 20.0F, false));
    }
}
