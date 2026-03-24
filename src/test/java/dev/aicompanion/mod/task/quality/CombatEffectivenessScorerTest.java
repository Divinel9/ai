package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatEffectivenessScorerTest {
    @Test
    void testNoHitHighScore() {
        float score = new CombatEffectivenessScorer().scoreCombat(20, 0, 3, 40);

        assertTrue(score > 10.0f);
    }
}
