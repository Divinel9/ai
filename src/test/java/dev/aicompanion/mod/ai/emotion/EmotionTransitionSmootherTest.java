package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionTransitionSmootherTest {
    @Test
    void testSmoothTransition() {
        EmotionTransitionSmoother smoother = new EmotionTransitionSmoother();
        assertEquals(EmotionState.CALM, smoother.smoothTransition(EmotionState.CALM, EmotionState.HAPPY, 10L));
    }

    @Test
    void testEmergencyBypass() {
        EmotionTransitionSmoother smoother = new EmotionTransitionSmoother();
        assertTrue(smoother.isEmergencyTransition(EmotionState.AFRAID));
    }
}
