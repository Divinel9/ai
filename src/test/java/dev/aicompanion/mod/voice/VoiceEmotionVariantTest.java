package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class VoiceEmotionVariantTest {
    @Test void testVariantDiversity() {
        VoiceEmotionVariant variant = new VoiceEmotionVariant();
        assertNotEquals(variant.getVariant(EmotionState.CALM, 0), variant.getVariant(EmotionState.CALM, 1));
    }

    @Test void testExtendedVariants() {
        VoiceEmotionVariant variant = new VoiceEmotionVariant();
        assertNotEquals(variant.getVariant(EmotionState.EXCITED, 0), variant.getVariant(EmotionState.EXCITED, 1));
        assertNotEquals(variant.getVariant(EmotionState.BORED, 0), variant.getVariant(EmotionState.TIRED, 0));
    }

    @Test void exposesCombatAndDiscoverySpecialVariants() {
        VoiceEmotionVariant variant = new VoiceEmotionVariant();
        assertTrue(variant.getCombatVariant(EmotionState.ALERT, 0).matches("긴박한|공격적"));
        assertTrue(variant.getDiscoveryVariant(0).matches("놀란|감탄"));
    }
}
