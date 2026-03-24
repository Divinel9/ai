package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CombatThreatScorerTest {
    @Test
    void testMultipleHostilesHighScore() {
        int score = CombatThreatScorer.calculateThreatScore(
            0.35F,
            List.of(
                new CombatThreatScorer.ThreatSample(4.0D, 12),
                new CombatThreatScorer.ThreatSample(9.0D, 10),
                new CombatThreatScorer.ThreatSample(25.0D, 8)
            )
        );
        assertTrue(score >= CombatThreatScorer.THREAT_CRITICAL_THRESHOLD);
    }
}
