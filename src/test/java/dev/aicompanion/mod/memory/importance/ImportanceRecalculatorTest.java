package dev.aicompanion.mod.memory.importance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ImportanceRecalculatorTest {
    @Test
    void increasesWithReferencesAndDropsWithAge() {
        MemoryEvent event = new MemoryEvent(MemoryEventType.OBSERVATION, "gather:pickup:item=diamond", 1, 0L, BlockPos.ORIGIN);

        assertEquals(2, ImportanceRecalculator.recalculate(event, 0L, 5, 0));
        assertEquals(1, ImportanceRecalculator.recalculate(event, 24000L * 5L, 0, 0));
    }
}
