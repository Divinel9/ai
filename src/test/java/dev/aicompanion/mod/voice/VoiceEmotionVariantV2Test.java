package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceEmotionVariantV2Test {
    @Test
    void testWhisperMode() {
        VoiceEmotionVariant.VoiceWhisperParams params = new VoiceEmotionVariant().applyWhisperMode(true);
        assertEquals(0.3D, params.volume(), 1.0E-9D);
    }

    @Test
    void testAutoWhisper() {
        assertTrue(new VoiceEmotionVariant().shouldWhisper(1, 5.0D));
    }
}
