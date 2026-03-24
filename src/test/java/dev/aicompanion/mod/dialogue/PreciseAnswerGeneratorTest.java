package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PreciseAnswerGeneratorTest {
    @Test
    void testStatAnswer() {
        assertEquals("dialogue:answer:stat:health=15.0", new PreciseAnswerGenerator().generateStatAnswer("health", 15.0F));
    }

    @Test
    void testMemoryBasedAnswer() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "memory:test", 1, 0L, BlockPos.ORIGIN);
        assertTrue(new PreciseAnswerGenerator().answerFromMemory("기억나?", memory).startsWith("answer.memory:"));
    }

    @Test
    void testUncertainResponse() {
        assertEquals("answer.uncertain", new PreciseAnswerGenerator().generateUncertainResponse(0.2D));
    }
}
