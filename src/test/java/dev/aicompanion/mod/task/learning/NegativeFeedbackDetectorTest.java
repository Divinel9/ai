package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NegativeFeedbackDetectorTest {
    @Test
    void testFailureCodeDetected() {
        assertTrue(new NegativeFeedbackDetector().isNegative("task:failed:resource_missing"));
    }
}
