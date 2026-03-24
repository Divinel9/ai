package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UtilityTaskControllerInventoryTest {
    @Test
    void warnsAndQueuesStoreWhenInventoryIsNearlyFullAndContainerExists() {
        assertTrue(UtilityTaskController.shouldManageInventoryPressure(3));
        assertEquals("utility:inventory_pressure:queue_store:3", UtilityTaskController.inventoryPressureMessage(3, true));
    }

    @Test
    void doesNothingWhenThereIsEnoughFreeCapacity() {
        assertFalse(UtilityTaskController.shouldManageInventoryPressure(10));
        assertEquals("", UtilityTaskController.inventoryPressureMessage(10, true));
    }

    @Test
    void warnsWhenInventoryIsFullButNoContainerExists() {
        assertEquals("utility:inventory_pressure:no_container:3", UtilityTaskController.inventoryPressureMessage(3, false));
    }
}
