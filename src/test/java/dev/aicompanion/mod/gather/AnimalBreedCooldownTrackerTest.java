package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalBreedCooldownTrackerTest {
    @Test
    void testCanBreed() {
        AnimalBreedCooldownTracker tracker = new AnimalBreedCooldownTracker();
        tracker.recordBreeding("cow-1", 1_000L);

        assertFalse(tracker.canBreed("cow-1", 6_500L));
        assertTrue(tracker.canBreed("cow-1", 7_000L));
    }
}
