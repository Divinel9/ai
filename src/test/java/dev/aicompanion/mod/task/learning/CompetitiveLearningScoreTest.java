package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class CompetitiveLearningScoreTest {
    @Test
    void testScoreCalculated() {
        int score = new CompetitiveLearningScore().calculateCompetitiveScore(
            Map.of("mining", 40, "building", 30),
            Map.of("mining", 35, "building", 30)
        );

        assertTrue(score > 0);
    }
}
