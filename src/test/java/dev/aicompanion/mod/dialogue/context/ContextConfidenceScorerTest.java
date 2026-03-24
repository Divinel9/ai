package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ContextConfidenceScorerTest {
    private final ContextConfidenceScorer scorer = new ContextConfidenceScorer();

    @Test
    void baseConfidenceAppliesWithoutEvidence() {
        assertEquals(0.3D, scorer.score("mine", List.of()));
    }

    @Test
    void manyEvidencePointsCapAtOne() {
        assertEquals(1.0D, scorer.score("mine", List.of("a", "b", "c", "d")));
    }

    @Test
    void confidentThresholdIsRespected() {
        assertTrue(scorer.isConfident(0.7D));
        assertFalse(scorer.isConfident(0.5D));
    }

    @Test
    void testConfidenceScoring() {
        assertTrue(scorer.scoreConfidence("나무 캐줘", "캐줘", List.of("나무 캐줘", "집 짓기")) > 0.5D);
    }

    @Test
    void testFallbackStrategy() {
        assertEquals(ContextConfidenceScorer.FALLBACK_IGNORE, scorer.getFallbackStrategy(0.9D));
        assertEquals(ContextConfidenceScorer.FALLBACK_CONFIRM, scorer.getFallbackStrategy(0.2D));
    }
}
