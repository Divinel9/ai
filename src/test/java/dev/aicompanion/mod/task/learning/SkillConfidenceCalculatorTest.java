package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SkillConfidenceCalculatorTest {
    @Test
    void testHighLevelHighConfidence() {
        float confidence = new SkillConfidenceCalculator().calculateConfidence("mining", 80, 40, 90);

        assertTrue(confidence > 0.6f);
    }
}
