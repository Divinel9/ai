package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class InventoryControllerTargetMatchingTest {
    @Test
    void matchesExactTargetIdWithoutCountingCompressedOrProcessedVariants() {
        assertTrue(InventoryController.matchesExactTargetId("redstone", "redstone"));
        assertFalse(InventoryController.matchesExactTargetId("redstone_block", "redstone"));
        assertTrue(InventoryController.matchesExactTargetId("lapis_lazuli", "lapis_lazuli"));
        assertFalse(InventoryController.matchesExactTargetId("lapis_block", "lapis_lazuli"));
        assertTrue(InventoryController.matchesExactTargetId("raw_iron", "raw_iron"));
        assertFalse(InventoryController.matchesExactTargetId("iron_ingot", "raw_iron"));
        assertTrue(InventoryController.matchesExactTargetId("coal", "coal"));
        assertFalse(InventoryController.matchesExactTargetId("coal_block", "coal"));
    }
}
