package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EmotionalStabilityIndexTest {
    @Test
    void testStabilityCalculation() {
        double stability = new EmotionalStabilityIndex().calculateStability(List.of(EmotionState.CALM, EmotionState.CALM, EmotionState.HAPPY));
        assertTrue(stability >= 0.0D && stability <= 1.0D);
    }
}
