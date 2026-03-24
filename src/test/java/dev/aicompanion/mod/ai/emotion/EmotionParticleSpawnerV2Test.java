package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionParticleSpawnerV2Test {
    @Test
    void testParticleSelection() {
        assertEquals("HEART", new EmotionParticleSpawner().selectParticle(EmotionState.HAPPY));
    }

    @Test
    void testCompoundParticle() {
        assertEquals("FLAME", new EmotionParticleSpawner().selectCompoundParticle(CompoundEmotionState.CompoundEmotion.BATTLE_READY));
    }
}
