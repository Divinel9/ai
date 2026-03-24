package dev.aicompanion.mod.memory.cleanup;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryDeduplicatorTest {
    @Test
    void countsDuplicateEventsInSameWindow() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "same", 1, 1L, BlockPos.ORIGIN);
        memory.record(MemoryEventType.OBSERVATION, "same", 1, 2L, BlockPos.ORIGIN);
        memory.record(MemoryEventType.OBSERVATION, "same", 1, 3L, BlockPos.ORIGIN);

        assertEquals(2, MemoryDeduplicator.deduplicate(memory, "observation"));
    }
}
