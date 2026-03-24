package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionPerformanceModifierTest {
    @Test
    void testPerformanceByEmotion() {
        assertTrue(new EmotionPerformanceModifier().getPerformanceModifier(EmotionState.HAPPY) > 1.0D);
    }
}
