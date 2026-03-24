package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CompoundEmotionStateTest {
    @Test
    void testCompoundEmotionCreation() {
        CompoundEmotionState state = new CompoundEmotionState();
        assertEquals(CompoundEmotionState.CompoundEmotion.CONTENT, state.resolve(EmotionState.HAPPY, EmotionState.TIRED));
    }

    @Test
    void testCompoundResolution() {
        CompoundEmotionState state = new CompoundEmotionState();
        assertEquals(CompoundEmotionState.CompoundEmotion.BATTLE_READY, state.resolve(EmotionState.ALERT, EmotionState.EXCITED));
    }

    @Test
    void testBehaviorModifier() {
        CompoundEmotionState state = new CompoundEmotionState();
        assertTrue(state.getBehaviorModifier(CompoundEmotionState.CompoundEmotion.ANXIOUS) > 1.0D);
    }
}
