package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PathfindingEfficiencyScorerTest {
    @Test
    void testNearDirectPathHighScore() {
        float score = new PathfindingEfficiencyScorer().scorePathfinding(10.0d, 11.0d, 12);

        assertTrue(score > 1.0f);
    }
}
