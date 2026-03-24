package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryConsolidatorTest {

    @Test
    void testDuplicateDetection() {
        MemoryConsolidator consolidator = new MemoryConsolidator();
        MemoryEvent first = new MemoryEvent(MemoryEventType.OBSERVATION, "gather:item=coal", 2, 100L, new BlockPos(8, 20, 8));
        MemoryEvent second = new MemoryEvent(MemoryEventType.OBSERVATION, "gather:item=coal", 2, 140L, new BlockPos(10, 20, 8));

        List<MemoryConsolidator.DuplicatePair> duplicates = consolidator.findDuplicates(List.of(first, second));

        assertEquals(1, duplicates.size());
        assertEquals(first, duplicates.getFirst().primary());
        assertEquals(second, duplicates.getFirst().duplicate());
    }

    @Test
    void testMemoryMerge() {
        MemoryConsolidator consolidator = new MemoryConsolidator();
        MemoryEvent first = new MemoryEvent(MemoryEventType.OBSERVATION, "gather:item=coal", 2, 100L, new BlockPos(8, 20, 8));
        MemoryEvent second = new MemoryEvent(MemoryEventType.OBSERVATION, "gather:item=coal", 4, 140L, new BlockPos(10, 20, 8));

        MemoryEvent merged = consolidator.mergeMemories(first, second);

        assertEquals(4, merged.importance());
        assertEquals(140L, merged.gameTime());
        assertTrue(merged.summary().contains(":merged=2"));
    }
}
