package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class EmotionVoiceAdapterV2Test {
    @Test
    void testPitchByEmotion() {
        EmotionVoiceAdapter adapter = new EmotionVoiceAdapter();
        assertEquals(1.15D, adapter.getPitchForEmotion(EmotionState.HAPPY), 1.0E-9D);
        assertEquals(0.85D, adapter.getPitchForEmotion(EmotionState.SAD), 1.0E-9D);
    }

    @Test
    void testSpeedByEmotion() {
        EmotionVoiceAdapter adapter = new EmotionVoiceAdapter();
        assertEquals(1.3D, adapter.getSpeedForEmotion(EmotionState.AFRAID), 1.0E-9D);
        assertEquals(0.8D, adapter.getSpeedForEmotion(EmotionState.TIRED), 1.0E-9D);
    }

    @Test
    void testCompositeTtsParams() {
        Map<String, Double> params = new EmotionVoiceAdapter().buildEmotionTtsParams(EmotionState.EXCITED, 1.0D);
        assertTrue(params.get("pitch") > 1.2D);
        assertTrue(params.get("speed") >= 1.25D);
        assertTrue(params.get("volume") > 1.0D);
    }
}
