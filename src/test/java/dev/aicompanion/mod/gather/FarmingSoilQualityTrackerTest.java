package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingSoilQualityTrackerTest {
    @Test
    void testAssessSoilQuality() {
        FarmingSoilQualityTracker tracker = new FarmingSoilQualityTracker();

        assertEquals(0, tracker.scoreFromSignals(0, 0, false, false));
        assertEquals(89, tracker.scoreFromSignals(3, 14, true, true));
        assertEquals(39, tracker.scoreFromSignals(2, 5, false, true));
    }
}
