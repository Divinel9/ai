package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalAgeTrackerTest {
    @Test
    void testTrackAge() {
        AnimalAgeTracker tracker = new AnimalAgeTracker();

        assertEquals("animal:age:id=cow:1:ticks=12000:stage=baby", tracker.emitCode("cow:1", tracker.trackAge("cow:1", 1000L, 13000L)));
        assertEquals("animal:age:id=cow:1:ticks=30000:stage=adult", tracker.emitCode("cow:1", tracker.trackAge("cow:1", 1000L, 31000L)));
    }
}
