package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingWaterProximityScorerTest {
    @Test
    void testScoreWaterProximity() {
        FarmingWaterProximityScorer scorer = new FarmingWaterProximityScorer();

        assertEquals(100, scorer.scoreDistance(4));
        assertEquals(76, scorer.scoreDistance(6));
        assertEquals(28, scorer.scoreDistance(10));
    }
}
