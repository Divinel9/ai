package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryEventTypeIndexTest {

    @Test
    void findsIndexedEventsByType() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-a", 1, 10L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-b", 1, 20L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-c", 1, 30L, pos);

        assertEquals(3, memorySystem.findEventsByType(MemoryEventType.OBSERVATION, 10).size());
    }

    @Test
    void excludesOtherTypesFromIndexedLookup() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-a", 1, 10L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-a", 1, 20L, pos);

        assertEquals(1, memorySystem.findEventsByType(MemoryEventType.ACTION_OUTCOME, 10).size());
    }

    @Test
    void respectsLookupLimitWithNewestEventsFirst() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-a", 1, 10L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-b", 1, 20L, pos);

        assertEquals("obs-b", memorySystem.findEventsByType(MemoryEventType.OBSERVATION, 1).getFirst().summary());
    }

    @Test
    void resolvesStringAliasesForTypeLookup() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.POINT_OF_INTEREST, "poi-a", 1, 10L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-a", 1, 20L, pos);

        assertEquals("poi-a", memorySystem.findByType("poi", 1).getFirst().summary());
    }

    @Test
    void findsRecentEventsByStringType() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-a", 1, 10L, pos);
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-b", 1, 20L, pos);

        assertEquals("action-b", memorySystem.findRecentEvents("action_outcome", 1).getFirst().summary());
    }
}
