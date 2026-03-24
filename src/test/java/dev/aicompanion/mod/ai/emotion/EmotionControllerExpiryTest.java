package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionControllerExpiryTest {
    @Test void testExpiryReturnToCalm() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.ALERT, "danger", 0L);
        controller.tickExpiry(EmotionState.ALERT.getDurationTicks());
        assertEquals(EmotionState.CALM, controller.getCurrent());
    }

    @Test void excitedExpiresToCalm() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.EXCITED, "task", 0L);
        controller.tick(1200L);
        assertEquals(EmotionState.CALM, controller.getCurrent());
    }

    @Test void calmNeverExpires() {
        EmotionController controller = new EmotionController();
        controller.tick(999999L);
        assertEquals(EmotionState.CALM, controller.getCurrent());
    }

    @Test void afraidExpiresToCalm() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.AFRAID, "health", 100L);
        controller.tick(700L);
        assertEquals(EmotionState.CALM, controller.getCurrent());
    }

    @Test void forcedEmotionUsesRequestedDuration() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.HAPPY, 600, 10L);
        controller.tick(609L);
        assertEquals(EmotionState.HAPPY, controller.getCurrent());
        controller.tick(610L);
        assertEquals(EmotionState.CALM, controller.getCurrent());
    }
}
