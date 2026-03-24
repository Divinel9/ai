package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionConflictResolverTest {
    @Test
    void choosesStrongerEmotionByIntensity() {
        EmotionConflictResolver resolver = new EmotionConflictResolver();
        EmotionConflictResolver.ConflictOutcome outcome = resolver.resolve(EmotionState.HAPPY, EmotionState.AFRAID, 0.3F, 0.9F);
        assertEquals(EmotionState.AFRAID, outcome.dominant());
    }
}
