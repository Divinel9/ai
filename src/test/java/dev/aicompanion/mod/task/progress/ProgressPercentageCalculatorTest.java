package dev.aicompanion.mod.task.progress;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ProgressPercentageCalculatorTest {
    @Test
    void testHalfCompletedPlan() {
        assertEquals(0.5f, ProgressPercentageCalculator.calculateProgress(4, 2));
    }
}
