package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PerformanceComparatorTest {
    @Test
    void testImprovementDetected() {
        PerformanceComparator.ComparisonResult result =
            new PerformanceComparator().compare("building", 42, 30, PerformanceComparator.COMPARISON_INTERVAL_TICKS);

        assertEquals("improving", result.trend());
        assertTrue(result.delta() > 0);
    }
}
