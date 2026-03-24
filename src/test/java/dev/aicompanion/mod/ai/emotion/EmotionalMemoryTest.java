package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class EmotionalMemoryTest {
    @Test
    void testTriggerRecording() {
        EmotionalMemory memory = new EmotionalMemory();
        memory.recordEmotionalTrigger(EmotionState.ALERT, "combat.start", new BlockPos(0, 64, 0));
        assertEquals(1, memory.getRecords().size());
    }

    @Test
    void testLocationEmotionalAssociation() {
        EmotionalMemory memory = new EmotionalMemory();
        memory.recordEmotionalTrigger(EmotionState.ALERT, "combat.start", new BlockPos(0, 64, 0));
        assertEquals(EmotionState.ALERT, memory.getEmotionalAssociation(new BlockPos(1, 64, 1)));
    }
}
