package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ErrorRateTrackerTest {
    @Test
    void testHighErrorRateWarning() {
        ErrorRateTracker tracker = new ErrorRateTracker();
        tracker.recordError("mining", "blocked");
        tracker.recordError("mining", "blocked");
        tracker.recordError("mining", "");

        assertTrue(tracker.getErrorRate("mining", 3) > ErrorRateTracker.ERROR_RATE_WARNING);
    }
}
