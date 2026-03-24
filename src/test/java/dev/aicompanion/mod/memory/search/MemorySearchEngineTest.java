package dev.aicompanion.mod.memory.search;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySearchEngineTest {
    @Test
    void findsDiamondRelatedEvents() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "gather:pickup:item=diamond:count=1", 2, 10L, BlockPos.ORIGIN);
        memory.record(MemoryEventType.OBSERVATION, "gather:pickup:item=coal:count=1", 2, 20L, BlockPos.ORIGIN);

        assertEquals(1, MemorySearchEngine.search(memory, "diamond", 10).size());
    }
}
