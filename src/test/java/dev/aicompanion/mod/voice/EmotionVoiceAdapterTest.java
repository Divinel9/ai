package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class EmotionVoiceAdapterTest {
    @Test void happyUsesShimmerAndFastSpeed() {
        EmotionVoiceAdapter.VoiceEmotionParams params = new EmotionVoiceAdapter().getVoiceParams(EmotionState.HAPPY);
        assertEquals(1.3D, params.speed(), 1.0E-9D);
        assertEquals("alloy", params.voice());
    }

    @Test void sadUsesEchoVoice() {
        EmotionVoiceAdapter.VoiceEmotionParams params = new EmotionVoiceAdapter().getVoiceParams(EmotionState.SAD);
        assertEquals(1.0D, params.speed(), 1.0E-9D);
        assertEquals("alloy", params.voice());
    }

    @Test void alertCutsSpeechLength() {
        EmotionVoiceAdapter adapter = new EmotionVoiceAdapter();
        assertEquals(36, adapter.getMaxChars(EmotionState.ALERT));
        assertEquals(72, adapter.getMaxChars(EmotionState.CALM));
    }
}
