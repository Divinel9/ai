package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionStatusEmitterV2Test {
    @Test
    void testNameplateEmotionCode() {
        assertEquals("emotion.nameplate.happy", new EmotionStatusEmitter().getNameplateEmotionCode(EmotionState.HAPPY));
    }

    @Test
    void testNameplateColor() {
        assertEquals("YELLOW", new EmotionStatusEmitter().getNameplateColor(EmotionState.ALERT));
    }

    @Test
    void testEmotionStatusCode() {
        assertTrue(new EmotionStatusEmitter().emitEmotionStatusCode(EmotionState.HAPPY, CompoundEmotionState.CompoundEmotion.CONTENT).contains("emotion.compound"));
    }
}
