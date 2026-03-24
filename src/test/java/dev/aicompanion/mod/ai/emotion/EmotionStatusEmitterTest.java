package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionStatusEmitterTest {
    @Test void testEmitChange() {
        assertEquals("emotion:changed:calm_to_alert", new EmotionStatusEmitter().emitChange(EmotionState.CALM, EmotionState.ALERT));
    }

    @Test void testSpeakTrigger() {
        assertEquals("emotion:speak:afraid", new EmotionStatusEmitter().emitSpeakTrigger(EmotionState.AFRAID));
    }

    @Test void testAfraidSpeak() {
        assertEquals("emotion:speak:afraid", new EmotionStatusEmitter().emitSpeakTrigger(EmotionState.AFRAID));
    }

    @Test void testHappySpeak() {
        assertEquals("emotion:speak:happy", new EmotionStatusEmitter().emitSpeakTrigger(EmotionState.HAPPY));
    }

    @Test void testBoredSpeak() {
        assertEquals("emotion:speak:bored", new EmotionStatusEmitter().emitSpeakTrigger(EmotionState.BORED));
    }
}
