package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class SkillRegressionDetectorTest {
    @Test
    void testSkillDropDetected() {
        assertTrue(new SkillRegressionDetector().detectRegression("mining", List.of(40, 33)).isPresent());
    }
}
