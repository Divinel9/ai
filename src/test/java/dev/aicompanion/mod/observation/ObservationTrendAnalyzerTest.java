package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ObservationTrendAnalyzerTest {
    @Test
    void detectsIncreasingAndDecreasingDirections() {
        assertEquals(ObservationTrendAnalyzer.Direction.INCREASING, ObservationTrendAnalyzer.directionForDeltaForTest(1.0D, 4.0D, 10.0D));
        assertEquals(ObservationTrendAnalyzer.Direction.DECREASING, ObservationTrendAnalyzer.directionForDeltaForTest(10.0D, 6.0D, 15.0D));
        assertEquals(ObservationTrendAnalyzer.Direction.STABLE, ObservationTrendAnalyzer.directionForDeltaForTest(2.0D, 2.8D, 10.0D));
    }

    @Test
    void onlyRepeatsAfterCooldown() {
        assertTrue(ObservationTrendAnalyzer.shouldReportForTest("", "observation:trend_report:metric=hostiles", Long.MIN_VALUE, 2400L, 6000L));
        assertTrue(ObservationTrendAnalyzer.shouldReportForTest("old", "new", 2400L, 3600L, 6000L));
        assertFalse(ObservationTrendAnalyzer.shouldReportForTest("same", "same", 2400L, 5000L, 6000L));
        assertTrue(ObservationTrendAnalyzer.shouldReportForTest("same", "same", 2400L, 9000L, 6000L));
    }
}
