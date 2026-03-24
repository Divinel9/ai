package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class EmotionNbtSerializerV2Test {
    @Test
    void testFullNbtSerialization() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.ALERT, 100, 10L);
        controller.getStressAccumulator().addStress(20.0D, "combat");
        EmotionNbtSerializer serializer = new EmotionNbtSerializer();
        serializer.captureFullState(controller);
        NbtCompound nbt = new NbtCompound();
        serializer.writeFullEmotionNbt(nbt);
        assertTrue(nbt.contains("stress"));
        assertTrue(nbt.contains("EmotionHistory"));
    }

    @Test
    void testFullNbtDeserialization() {
        EmotionNbtSerializer serializer = new EmotionNbtSerializer();
        NbtCompound nbt = new NbtCompound();
        nbt.putString("emotion_state", "alert");
        nbt.putLong("emotion_start_tick", 10L);
        nbt.putDouble("stress", 20.0D);
        EmotionNbtSerializer.EmotionFullSnapshot snapshot = serializer.readFullEmotionNbt(nbt);
        assertEquals(EmotionState.ALERT, snapshot.state());
        assertEquals(20.0D, snapshot.stress(), 1.0E-9D);
    }
}
