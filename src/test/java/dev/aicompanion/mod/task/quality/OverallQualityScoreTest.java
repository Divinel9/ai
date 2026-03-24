package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class OverallQualityScoreTest {
    @Test
    void testExcellentOverallScore() {
        int overall = new OverallQualityScore().calculateOverall(
            Map.of("combat", 0.84f, "build", 0.92f, "gather", 0.86f)
        );

        assertTrue(overall >= OverallQualityScore.OVERALL_EXCELLENT_THRESHOLD);
    }
}
