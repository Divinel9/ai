package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class EmotionSupportTest {
    @Test void speedModifierMatchesState() {
        EmotionSpeedModifier modifier = new EmotionSpeedModifier();
        assertEquals(0.8D, modifier.getSpeedMultiplier(EmotionState.TIRED));
        assertEquals(1.3D, modifier.getSpeedMultiplier(EmotionState.AFRAID));
        assertEquals(1.1D, modifier.getSpeedMultiplier(EmotionState.EXCITED));
        assertEquals(1.0D, modifier.getSpeedMultiplier(EmotionState.CALM));
    }

    @Test void serializerRoundTripsState() {
        EmotionNbtSerializer serializer = new EmotionNbtSerializer();
        NbtCompound nbt = new NbtCompound();
        serializer.writeNbt(nbt, EmotionState.ALERT, 77L);
        EmotionNbtSerializer.EmotionSnapshot snapshot = serializer.readNbt(nbt);
        assertEquals(EmotionState.ALERT, snapshot.state());
        assertEquals(77L, snapshot.startTick());
    }

    @Test void particleSpawnerMatchesState() {
        EmotionParticleSpawner spawner = new EmotionParticleSpawner();
        assertEquals("heart", spawner.getParticleTypeName(EmotionState.HAPPY).orElseThrow());
        assertEquals("angry_villager", spawner.getParticleTypeName(EmotionState.ALERT).orElseThrow());
        assertFalse(spawner.getParticleTypeName(EmotionState.CALM).isPresent());
    }

    @Test void statusEmitterUsesStatusCodes() {
        EmotionStatusEmitter emitter = new EmotionStatusEmitter();
        assertEquals("emotion:changed:calm_to_alert", emitter.emitChange(EmotionState.CALM, EmotionState.ALERT));
        assertEquals("emotion:speak:happy", emitter.emitSpeakTrigger(EmotionState.HAPPY));
    }
}
