package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class VoiceEmotionToneMapperTest {

    @Test
    void happySpeedIsFaster() {
        assertEquals(1.05D, VoiceEmotionToneMapper.mapSpeed(EmotionState.HAPPY));
    }

    @Test
    void sadSpeedIsSlower() {
        assertEquals(0.95D, VoiceEmotionToneMapper.mapSpeed(EmotionState.SAD));
    }

    @Test
    void alertSpeedIsFastest() {
        assertEquals(1.1D, VoiceEmotionToneMapper.mapSpeed(EmotionState.ALERT));
    }

    @Test
    void tiredSpeedIsSlowest() {
        assertEquals(0.9D, VoiceEmotionToneMapper.mapSpeed(EmotionState.TIRED));
    }

    @Test
    void calmDefaultSpeed() {
        assertEquals(1.0D, VoiceEmotionToneMapper.mapSpeed(EmotionState.CALM));
    }

    @Test
    void nullDefaultsToCalm() {
        assertEquals(1.0D, VoiceEmotionToneMapper.mapSpeed(null));
    }

    @Test
    void voiceHintNonNull() {
        for (EmotionState state : EmotionState.values()) {
            assertNotNull(VoiceEmotionToneMapper.mapVoiceHint(state));
        }
    }

    @Test
    void nullVoiceHintDefaultsToAlloy() {
        assertEquals("alloy", VoiceEmotionToneMapper.mapVoiceHint(null));
    }
}
