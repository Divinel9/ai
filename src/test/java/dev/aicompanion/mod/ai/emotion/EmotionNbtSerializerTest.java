package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class EmotionNbtSerializerTest {
    @Test void testWriteNbt() {
        EmotionController controller = new EmotionController();
        controller.forceEmotion(EmotionState.ALERT, 100);
        NbtCompound nbt = new NbtCompound();
        new EmotionNbtSerializer().writeNbt(nbt, controller);
        assertTrue(nbt.contains("CurrentEmotion"));
        assertTrue(nbt.contains("EmotionHistory"));
    }
}
