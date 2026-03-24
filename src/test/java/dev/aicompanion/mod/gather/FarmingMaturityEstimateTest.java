package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingMaturityEstimateTest {
    @Test
    void estimatesTicksToMatureCorrectly() {
        assertEquals(9000L, FarmingTaskController.estimateTicksToMature(4, 7, 3000L));
        assertEquals(0L, FarmingTaskController.estimateTicksToMature(7, 7, 3000L));
    }

    @Test
    void formatsTwoMinutesCorrectly() {
        String result = FarmingTaskController.formatMaturityEstimate(2400L);
        assertEquals("maturity:in_ticks:2400", result);
    }

    @Test
    void formatsSecondsWhenUnderOneMinute() {
        String result = FarmingTaskController.formatMaturityEstimate(600L);
        assertEquals("maturity:in_ticks:600", result);
    }
}
