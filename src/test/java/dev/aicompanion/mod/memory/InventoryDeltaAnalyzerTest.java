package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
