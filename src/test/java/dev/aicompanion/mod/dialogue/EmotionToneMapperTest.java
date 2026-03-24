package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.voice.VoiceEmotionTone;
import org.junit.jupiter.api.Test;

final class EmotionToneMapperTest {
    @Test
    void testAllTones() {
        assertEquals("dialogue:tone:calm", EmotionToneMapper.getTone(EmotionState.CALM));
        assertEquals("dialogue:tone:happy", EmotionToneMapper.getTone(EmotionState.HAPPY));
        assertEquals("dialogue:tone:sad", EmotionToneMapper.getTone(EmotionState.SAD));
        assertEquals("dialogue:tone:alert", EmotionToneMapper.getTone(EmotionState.ALERT));
        assertEquals("dialogue:tone:afraid", EmotionToneMapper.getTone(EmotionState.AFRAID));
        assertEquals("dialogue:tone:excited", EmotionToneMapper.getTone(EmotionState.EXCITED));
        assertEquals("dialogue:tone:bored", EmotionToneMapper.getTone(EmotionState.BORED));
        assertEquals("dialogue:tone:tired", EmotionToneMapper.getTone(EmotionState.TIRED));
    }

    @Test
    void testEmotionToVariantMapping() {
        assertEquals("tone.happy", EmotionToneMapper.mapEmotionToResponseVariant(EmotionState.HAPPY));
        assertEquals("tone.afraid", EmotionToneMapper.mapEmotionToResponseVariant(EmotionState.ALERT));
    }

    @Test
    void testToneIntensityByDuration() {
        assertTrue(EmotionToneMapper.getToneIntensity(EmotionState.EXCITED, 200.0D) > 0.8D);
    }

    @Test
    void stringMapperUsesDialogueToneCodes() {
        assertEquals("dialogue:tone:excited", EmotionToneMapper.mapToToneCode("EXCITED"));
        assertEquals("dialogue:tone:alert", EmotionToneMapper.mapToToneCode("ALERT"));
    }

    @Test
    void dialogueToneMapsToVoiceEnum() {
        assertEquals(VoiceEmotionTone.WORRIED, EmotionToneMapper.toVoiceEmotionTone("dialogue:tone:afraid"));
    }
}
