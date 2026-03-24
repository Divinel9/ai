package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class VoiceEmotionModulatorTest {
    @Test
    void modulatesSpeedForExcitedSpeech() {
        VoiceEmotionModulator modulator = new VoiceEmotionModulator();
        VoiceReplyRequest request = new VoiceReplyRequest(null, null, "status", "en", false);
        VoiceEmotionModulator.ModulatedVoice voice = modulator.modulate(request, EmotionState.EXCITED, 1.0D, SocialStyle.PLAYFUL);
        assertTrue(voice.speed() > 1.0D);
    }
}
