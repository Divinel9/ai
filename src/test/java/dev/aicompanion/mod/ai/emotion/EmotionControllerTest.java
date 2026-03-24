package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EmotionControllerTest {
    @Test void transitionsFromCalmToAlert() {
        EmotionController controller = new EmotionController();
        assertTrue(controller.requestTransition(EmotionState.ALERT, "enemy", 10L));
        assertEquals(EmotionState.ALERT, controller.getCurrent());
    }

    @Test void higherPriorityOverridesCurrentEmotion() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.ALERT, "enemy", 10L);
        assertTrue(controller.requestTransition(EmotionState.AFRAID, "low_health", 12L));
        assertEquals(EmotionState.AFRAID, controller.getCurrent());
    }

    @Test void lowerPriorityTransitionIsRejected() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.AFRAID, "low_health", 10L);
        assertFalse(controller.requestTransition(EmotionState.HAPPY, "success", 20L));
        assertEquals(EmotionState.AFRAID, controller.getCurrent());
    }

    @Test void testForceEmotion() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.AFRAID, "low_health", 10L);
        controller.forceEmotion(EmotionState.HAPPY, 600);
        assertEquals(EmotionState.HAPPY, controller.getCurrent());
    }

    @Test void testEmotionHistoryMaxSize() {
        EmotionController controller = new EmotionController();
        for (int i = 0; i < 11; i++) {
            controller.forceEmotion(i % 2 == 0 ? EmotionState.ALERT : EmotionState.HAPPY, 100);
        }
        assertEquals(EmotionController.MAX_EMOTION_HISTORY, controller.getRecentEmotionChanges(20).size());
    }

    @Test void testGetRecentEmotionChanges() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.ALERT, 100);
        controller.forceEmotion(EmotionState.AFRAID, 100);
        controller.forceEmotion(EmotionState.HAPPY, 100);
        List<String> changes = controller.getRecentEmotionChanges(2);
        assertEquals(2, changes.size());
        assertTrue(changes.get(0).contains("afraid") || changes.get(0).contains("happy"));
    }

    @Test void testPlayerDamagedAlert() {
        EmotionController controller = new EmotionController();
        controller.onPlayerDamaged();
        assertEquals(EmotionState.ALERT, controller.getCurrent());
    }

    @Test void testPlayerDeathSad() {
        EmotionController controller = new EmotionController();
        controller.onPlayerDeath();
        assertEquals(EmotionState.SAD, controller.getCurrent());
    }

    @Test void testDesensitization() {
        EmotionController controller = new EmotionController();
        for (int i = 0; i < EmotionController.DESENSITIZE_THRESHOLD; i++) {
            controller.forceEmotion(EmotionState.ALERT, 100);
            controller.forceEmotion(EmotionState.CALM, 0);
        }
        controller.forceEmotion(EmotionState.ALERT, 100);
        assertEquals(EmotionController.DESENSITIZE_DELAY_MULTIPLIER, controller.getReactionDelayMultiplier());
    }

    @Test void testEmotionCooldown() {
        EmotionController controller = new EmotionController();
        assertTrue(controller.requestTransition(EmotionState.ALERT, "enemy", 100L));
        assertFalse(controller.requestTransition(EmotionState.ALERT, "enemy", 120L));
    }

    @Test void testIntensityDecay() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.ALERT, 100);
        controller.setIntensity(1.0F);
        controller.tick(100L);
        assertEquals(0.9D, controller.getIntensity(), 1.0E-6D);
    }

    @Test void testResolveConflict() {
        EmotionController controller = new EmotionController();
        assertSame(EmotionState.ALERT, controller.resolveConflict(EmotionState.ALERT, EmotionState.TIRED));
    }

    @Test void testEmotionStats() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.CALM, 0);
        controller.forceEmotion(EmotionState.CALM, 0);
        controller.forceEmotion(EmotionState.CALM, 0);
        controller.forceEmotion(EmotionState.CALM, 0);
        controller.forceEmotion(EmotionState.ALERT, 100);
        assertEquals(0.8D, controller.getEmotionStats().get(EmotionState.CALM), 1.0E-6D);
        assertEquals(0.2D, controller.getEmotionStats().get(EmotionState.ALERT), 1.0E-6D);
    }
}
