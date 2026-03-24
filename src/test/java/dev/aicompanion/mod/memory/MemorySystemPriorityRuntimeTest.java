package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemPriorityRuntimeTest {

    @Test
    void dequeuesHighPriorityMemoryFirst() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "routine sort", 1, 10L, BlockPos.ORIGIN);
        system.record(MemoryEventType.HAZARD, "combat danger", 5, 20L, BlockPos.ORIGIN);

        MemoryEvent dequeued = system.dequeuePriorityMemory();

        assertTrue(dequeued.summary().contains("combat"));
    }

    @Test
    void restoresFromBackupAndGeneratesStats() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "gather wood", 2, 10L, BlockPos.ORIGIN);
        NbtCompound backup = new NbtCompound();
        system.createBackup(backup);

        MemorySystem restored = new MemorySystem();
        restored.restoreFromBackup(backup);
        Map<String, Object> stats = restored.generateMemoryStats();

        assertEquals(1, stats.get(MemoryStatsGenerator.STAT_TOTAL));
    }

    @Test
    void tracksFrequentlyAccessedMemories() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "gather wood", 2, 10L, BlockPos.ORIGIN);
        MemoryEvent event = system.snapshot().getFirst();
        for (int i = 0; i < 5; i++) {
            system.findRecentEvents(MemoryEventType.OBSERVATION, 1);
        }

        List<MemoryEvent> frequent = system.getFrequentlyAccessedMemories(5);

        assertFalse(frequent.isEmpty());
        assertEquals(event.summary(), frequent.getFirst().summary());
    }
}
