package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.minecraft.particle.ParticleTypes;
import org.junit.jupiter.api.Test;

final class EmotionParticleSpawnerTest {
    @Test void testParticleMapping() {
        EmotionParticleSpawner spawner = new EmotionParticleSpawner();
        assertEquals(ParticleTypes.HEART, spawner.getParticleType(EmotionState.HAPPY).orElseThrow());
        assertEquals(ParticleTypes.ANGRY_VILLAGER, spawner.getParticleType(EmotionState.ALERT).orElseThrow());
    }

    @Test void testSpawnInterval() {
        EmotionParticleSpawner spawner = new EmotionParticleSpawner();
        assertEquals(200, spawner.getSpawnIntervalTicks(EmotionState.HAPPY));
        assertEquals(100, spawner.getSpawnIntervalTicks(EmotionState.ALERT));
    }

    @Test void spawnParticleReturnsFalseWhenContextMissing() {
        EmotionParticleSpawner spawner = new EmotionParticleSpawner();
        assertFalse(spawner.spawnParticle(null, null));
    }
}
