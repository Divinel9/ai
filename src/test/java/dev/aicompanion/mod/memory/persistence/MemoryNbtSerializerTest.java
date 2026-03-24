package dev.aicompanion.mod.memory.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryNbtSerializerTest {
    @Test
    void roundTripsAllEvents() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "gather:pickup:item=diamond:count=1", 2, 10L, BlockPos.ORIGIN);

        MemorySystem restored = MemoryNbtSerializer.deserializeAll(MemoryNbtSerializer.serializeAll(memory));

        assertEquals(memory.snapshot().size(), restored.snapshot().size());
    }
}
