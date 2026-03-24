package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TimingOptimizationLearnerTest {
    @Test
    void testDayMiningBetter() {
        TimingOptimizationLearner learner = new TimingOptimizationLearner();
        learner.recordTiming("mining", 1000L, true);
        learner.recordTiming("mining", 2000L, true);
        learner.recordTiming("mining", 3000L, true);
        learner.recordTiming("mining", 14000L, false);

        assertTrue(learner.getBestTime("mining").isPresent());
        assertTrue(learner.getBestTime("mining").orElseThrow() < 6000L);
    }
}
