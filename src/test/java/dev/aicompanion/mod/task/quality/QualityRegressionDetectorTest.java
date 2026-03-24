package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class QualityRegressionDetectorTest {
    @Test
    void testScoreDropDetected() {
        assertTrue(new QualityRegressionDetector().detectRegression("build", List.of(0.9f, 0.7f)).isPresent());
    }
}
