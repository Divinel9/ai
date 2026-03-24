package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionIdleBehaviorSelectorTest {
    @Test
    void testIdleBehaviorByEmotion() {
        EmotionIdleBehaviorSelector selector = new EmotionIdleBehaviorSelector();
        assertEquals("idle.wander_hum", selector.selectIdleBehavior(EmotionState.HAPPY));
    }

    @Test
    void testIdleBehaviorDuration() {
        EmotionIdleBehaviorSelector selector = new EmotionIdleBehaviorSelector();
        assertEquals(800, selector.getIdleBehaviorDuration(EmotionState.SAD));
    }
}
