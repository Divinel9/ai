package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class TtsEmotionToneTest {
    @Test void testHappyTone() {
        TtsEmotionTone.TtsConfig config = new TtsEmotionTone().getTtsConfig(EmotionState.HAPPY);
        assertEquals(1.3D, config.speed(), 1.0E-6D);
        assertEquals("alloy", config.voice());
    }

    @Test void testSadTone() {
        TtsEmotionTone.TtsConfig config = new TtsEmotionTone().getTtsConfig(EmotionState.SAD);
        assertEquals(1.0D, config.speed(), 1.0E-6D);
        assertEquals("alloy", config.voice());
    }

    @Test void testAlertTone() {
        TtsEmotionTone.TtsConfig config = new TtsEmotionTone().getTtsConfig(EmotionState.ALERT);
        assertEquals(1.5D, config.speed(), 1.0E-6D);
        assertEquals(20, config.maxChars());
    }

    @Test void testTiredTone() {
        assertEquals(0.9D, new TtsEmotionTone().getTtsConfig(EmotionState.TIRED).speed(), 1.0E-6D);
    }

    @Test void testAfraidTone() {
        TtsEmotionTone.TtsConfig config = new TtsEmotionTone().getTtsConfig(EmotionState.AFRAID);
        assertEquals(1.4D, config.speed(), 1.0E-6D);
        assertTrue(config.tremolo());
    }

    @Test void testExcitedTone() {
        TtsEmotionTone.TtsConfig config = new TtsEmotionTone().getTtsConfig(EmotionState.EXCITED);
        assertEquals(1.3D, config.speed(), 1.0E-6D);
        assertTrue(config.highPitch());
    }

    @Test void testBoredTone() {
        TtsEmotionTone.TtsConfig config = new TtsEmotionTone().getTtsConfig(EmotionState.BORED);
        assertEquals(0.8D, config.speed(), 1.0E-6D);
        assertTrue(config.lowPitch());
    }
}
