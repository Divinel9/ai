package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class InventoryDeltaAnalyzerTest {
    @Test
    void parsesInventorySummaryAndComputesTargetedGatherGain() {
        InventoryDeltaAnalyzer.InventoryDelta delta = InventoryDeltaAnalyzer.compare(
            "2xstick, 1xcoal",
            "2xstick, 1xcoal, 5xoak_log, 2xapple",
            "wood"
        );

        assertEquals(7, delta.totalGain());
        assertEquals(0, delta.totalLoss());
        assertEquals(5, delta.targetDelta());
        assertEquals(7, delta.netChange());
        assertEquals("oak_log", delta.largestGainItem());
        assertTrue(delta.summary().contains("target=5"));
    }

    @Test
    void computesInventoryLossForDeliveryStyleActions() {
        InventoryDeltaAnalyzer.InventoryDelta delta = InventoryDeltaAnalyzer.compare(
            "6xoak_log, 2xcoal",
            "1xoak_log, 2xcoal",
            "wood"
        );

        assertEquals(0, delta.totalGain());
        assertEquals(5, delta.totalLoss());
        assertEquals(-5, delta.targetDelta());
        assertEquals(-5, delta.netChange());
        assertEquals("oak_log", delta.largestLossItem());
        assertTrue(delta.summary().contains("top_loss=5xoak_log"));
    }

    @Test
    void detectsImportantItemLoss() {
        assertEquals(
            "inventory:lost:diamond:2",
            InventoryDeltaAnalyzer.detectItemLoss("5xdiamond, 1xstick", "3xdiamond, 1xstick")
        );
        assertEquals("", InventoryDeltaAnalyzer.detectItemLoss("2xcoal", "1xcoal"));
    }

    @Test
    void testDeltaAnalysis() {
        Map<String, Integer> delta = InventoryDeltaAnalyzer.analyzeDelta(
            Map.of("coal", 2, "diamond", 1),
            Map.of("coal", 14, "stick", 3)
        );

        assertEquals(12, delta.get("delta.gained:coal"));
        assertEquals(3, delta.get("delta.gained:stick"));
        assertEquals(1, delta.get("delta.lost:diamond"));
    }

    @Test
    void testSignificantDeltaRecording() {
        MemorySystem memory = new MemorySystem();
        memory.record(MemoryEventType.OBSERVATION, "baseline", 1, 10L, null);

        InventoryDeltaAnalyzer.recordSignificantDelta(
            Map.of("delta.gained:coal", 12, "delta.lost:dirt", 4),
            memory
        );

        assertTrue(memory.findRecentEvents(MemoryEventType.OBSERVATION, 5).stream()
            .anyMatch(event -> event.summary().equals("inventory:delta.gained:coal:12")));
    }
}
