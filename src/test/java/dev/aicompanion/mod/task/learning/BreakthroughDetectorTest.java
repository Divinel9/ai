package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BreakthroughDetectorTest {
    @Test
    void testSuddenImprovementDetected() {
        boolean breakthrough = new BreakthroughDetector().isBreakthrough("mining", 12, 0.2f);

        assertTrue(breakthrough);
    }
}
