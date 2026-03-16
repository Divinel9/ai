package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CraftingTaskControllerProgressTest {
    @Test
    void verifiesQueuedFurnaceStateFromRuntimeSlots() {
        assertTrue(CraftingTaskController.verifyFurnaceQueuedState(true, 1, true, true));
        assertTrue(CraftingTaskController.verifyFurnaceQueuedState(true, 1, false, false));
        assertFalse(CraftingTaskController.verifyFurnaceQueuedState(false, 1, true, true));
        assertFalse(CraftingTaskController.verifyFurnaceQueuedState(true, 0, true, true));
        assertFalse(CraftingTaskController.verifyFurnaceQueuedState(true, 1, false, true));
    }

    @Test
    void verifiesCraftedInventoryDeltaFromRuntimeCounts() {
        assertTrue(CraftingTaskController.verifyCraftedInventoryDelta(0, 4, 4));
        assertTrue(CraftingTaskController.verifyCraftedInventoryDelta(2, 6, 4));
        assertFalse(CraftingTaskController.verifyCraftedInventoryDelta(2, 5, 4));
        assertFalse(CraftingTaskController.verifyCraftedInventoryDelta(3, 3, 1));
    }
}
