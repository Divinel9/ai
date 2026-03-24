package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalProductQualityScorerTest {
    @Test
    void testScoreProductQuality() {
        AnimalProductQualityScorer scorer = new AnimalProductQualityScorer();

        assertEquals(82, scorer.scoreProductQuality("wool", 80, 60));
        assertEquals(100, scorer.scoreProductQuality("honey_bottle", 100, 100));
    }
}
