package dev.aicompanion.mod.task.evaluation;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TaskResultEvaluatorTest {
    private final TaskResultEvaluator evaluator = new TaskResultEvaluator();

    @Test
    void fastEfficientSuccessScoresHigh() {
        TaskScore score = evaluator.evaluate("mine", 100L, true, 1);
        assertTrue(score.score() >= 70);
    }

    @Test
    void failureScoresLow() {
        TaskScore score = evaluator.evaluate("mine", 500L, false, 10);
        assertTrue(score.score() < 50);
    }

    @Test
    void gradeThresholdWorks() {
        assertEquals("S", evaluator.getGrade(95));
    }
}
