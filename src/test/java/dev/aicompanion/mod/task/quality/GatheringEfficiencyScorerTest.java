package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatheringEfficiencyScorerTest {
    @Test
    void testHighYieldHighScore() {
        float score = new GatheringEfficiencyScorer().scoreGathering(12, 20, 1);

        assertTrue(score > 1.0f);
    }
}
