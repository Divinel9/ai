package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class MemoryAccessTrackerTest {

    @Test
    void testAccessRecording() {
        MemoryAccessTracker tracker = new MemoryAccessTracker();
        tracker.recordAccess("a", 10L);
        tracker.recordAccess("a", 20L);

        assertEquals(2, tracker.accessCount("a"));
    }

    @Test
    void testFrequentAccessRetrieval() {
        MemoryAccessTracker tracker = new MemoryAccessTracker();
        for (int i = 0; i < 5; i++) {
            tracker.recordAccess("a", i);
        }
        for (int i = 0; i < 6; i++) {
            tracker.recordAccess("b", i);
        }

        List<String> frequent = tracker.getFrequentlyAccessed(2);

        assertEquals(2, frequent.size());
        assertTrue(frequent.contains("a"));
        assertTrue(frequent.contains("b"));
    }
}
