package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MistakeMemoryStatusTest {

    @Test
    void recordsMistakeStatusAsObservation() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.recordMistakeStatus("mistake:mining:wrong_block:intended=coal_ore:actual=stone", 10L, BlockPos.ORIGIN);

        assertEquals(1, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void recentMistakesReturnNewestFirst() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.recordMistakeStatus("mistake:gather:wrong_item:intended=diamond:picked=rotten_flesh", 10L, BlockPos.ORIGIN);
        memorySystem.recordMistakeStatus("mistake:mining:wrong_block:intended=coal_ore:actual=stone", 20L, BlockPos.ORIGIN);

        assertEquals("mistake:mining:wrong_block:intended=coal_ore:actual=stone", memorySystem.findRecentMistakeStatuses(2).getFirst());
    }

    @Test
    void emptyMistakeHistoryReturnsEmptyList() {
        MemorySystem memorySystem = new MemorySystem();

        assertTrue(memorySystem.findRecentMistakeStatuses(5).isEmpty());
    }
}
