package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class QualityScoreCalculatorTest {
    @Test
    void testPerfectQuality() {
        float score = new QualityScoreCalculator().calculateQuality("build_house", 1.0f, 0, 1.0f);

        assertEquals(1.0f, score, 0.0001f);
    }
}
