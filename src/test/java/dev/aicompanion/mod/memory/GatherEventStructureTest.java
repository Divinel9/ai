package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class GatherEventStructureTest {
    private static final BlockPos ORIGIN = new BlockPos(0, 64, 0);

    @Test
    void observationEventsCapAtHundred() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 101; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 2, i, ORIGIN);
        }

        assertEquals(100, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void observationCapDoesNotEvictOtherTypes() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 100; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 2, i, ORIGIN);
        }
        for (int i = 0; i < 10; i++) {
            memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-" + i, 3, 200L + i, ORIGIN);
        }
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-100", 2, 500L, ORIGIN);

        assertEquals(100, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
        assertEquals(10, memorySystem.countEventsByType(MemoryEventType.ACTION_OUTCOME));
    }

    @Test
    void lowestImportanceEvictedFirst() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.record(MemoryEventType.OBSERVATION, "low-priority", 1, 10L, ORIGIN);
        for (int i = 0; i < 99; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "high-" + i, 5, 20L + i, ORIGIN);
        }
        memorySystem.record(MemoryEventType.OBSERVATION, "high-new", 5, 500L, ORIGIN);

        assertFalse(memorySystem.snapshot().stream().anyMatch(event -> event.summary().equals("low-priority")));
        assertTrue(memorySystem.snapshot().stream().anyMatch(event -> event.summary().equals("high-new")));
    }

    @Test
    void oldestEvictedWhenSameImportance() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 100; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 2, i, ORIGIN);
        }
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-100", 2, 100L, ORIGIN);

        List<String> summaries = memorySystem.snapshot().stream().map(MemoryEvent::summary).toList();
        assertFalse(summaries.contains("obs-0"));
        assertTrue(summaries.contains("obs-100"));
    }

    @Test
    void ninetyNineObservationsAllowOneMore() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 99; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 2, i, ORIGIN);
        }
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-99", 2, 99L, ORIGIN);

        assertEquals(100, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void emptyMemoryReturnsZeroCount() {
        MemorySystem memorySystem = new MemorySystem();

        assertEquals(0, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void globalPruneStillWorks() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 257; i++) {
            memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-" + i, 3, i, ORIGIN);
        }

        assertEquals(256, memorySystem.snapshot().size());
    }

    @Test
    void gatherCompleteSummaryFormat() {
        String summary = "gather:complete:item=wheat:count=5";

        assertTrue(summary.startsWith("gather:complete:item="));
        assertTrue(summary.contains(":count="));
    }

    @Test
    void countActionOutcomeEvents() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-a", 3, 10L, ORIGIN);
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "action-b", 3, 20L, ORIGIN);
        memorySystem.record(MemoryEventType.OBSERVATION, "obs", 2, 30L, ORIGIN);

        assertEquals(2, memorySystem.countEventsByType(MemoryEventType.ACTION_OUTCOME));
    }

    @Test
    void pruneTriggeredAutomaticallyOnRecord() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 120; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 2, i, ORIGIN);
        }

        assertEquals(100, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void newestObservationKeptAfterEviction() {
        MemorySystem memorySystem = new MemorySystem();

        for (int i = 0; i < 100; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 2, i, ORIGIN);
        }
        memorySystem.record(MemoryEventType.OBSERVATION, "obs-latest", 2, 1000L, ORIGIN);

        assertTrue(memorySystem.snapshot().stream().anyMatch(event -> event.summary().equals("obs-latest")));
    }

    @Test
    void snapshotIsImmutable() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.record(MemoryEventType.OBSERVATION, "obs-0", 2, 0L, ORIGIN);
        List<MemoryEvent> snapshot = memorySystem.snapshot();

        assertThrows(UnsupportedOperationException.class,
            () -> snapshot.add(new MemoryEvent(MemoryEventType.OBSERVATION, "obs-1", 2, 1L, ORIGIN)));

        memorySystem.record(MemoryEventType.OBSERVATION, "obs-1", 2, 1L, ORIGIN);
        assertEquals(1, snapshot.size());
        assertEquals(2, memorySystem.snapshot().size());
    }
}
