package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TrialAndErrorLearnerTest {
    @Test
    void testSecondAttemptSuccess() {
        float gain = new TrialAndErrorLearner().learnFromTrial("mining", true, 2);

        assertTrue(gain > 0.0f);
    }
}
