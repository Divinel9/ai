package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalProductTrackerTest {
    @Test
    void testTrackProduct() {
        AnimalProductTracker tracker = new AnimalProductTracker();

        tracker.trackProduct("cow", "leather", 3);
        tracker.trackProduct("cow", "leather", 2);

        assertEquals(5, tracker.getProductTotal("leather"));
    }
}
