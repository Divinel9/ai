package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ObservationStabilityScorerTest {
    @Test
    void testCalmDayHighStability() {
        int score = ObservationStabilityScorer.calculateStabilityScore(0, 0, 10);
        assertTrue(score > ObservationStabilityScorer.STABILITY_UNSTABLE_THRESHOLD);
    }
}
