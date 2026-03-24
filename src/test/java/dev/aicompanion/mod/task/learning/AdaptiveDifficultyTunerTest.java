package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AdaptiveDifficultyTunerTest {
    @Test
    void testTooEasyIncreaseDifficulty() {
        float difficulty = new AdaptiveDifficultyTuner().tuneDifficulty("mining", 65, 0.95f);

        assertTrue(difficulty > 1.0f);
    }
}
