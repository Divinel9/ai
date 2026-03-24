package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TeachingEffectivenessScorerTest {
    @Test
    void testDemoMethodHighScore() {
        float score = new TeachingEffectivenessScorer().scoreEffectiveness("demo", "mining", 0.9f);

        assertTrue(score > 0.8f);
    }
}
