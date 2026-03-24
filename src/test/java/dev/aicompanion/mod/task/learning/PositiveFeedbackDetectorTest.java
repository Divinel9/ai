package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PositiveFeedbackDetectorTest {
    @Test
    void testSuccessCodeDetected() {
        assertTrue(new PositiveFeedbackDetector().isPositive("task:success:build_complete"));
    }
}
