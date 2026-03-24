package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EfficiencyScoreCalculatorTest {
    @Test
    void testHighEfficiencyScore() {
        float score = new EfficiencyScoreCalculator().calculateEfficiency("mining", 2, 10, 20);

        assertTrue(score > 2.0f);
    }
}
