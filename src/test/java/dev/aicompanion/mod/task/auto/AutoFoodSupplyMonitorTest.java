package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoFoodSupplyMonitorTest {
    @Test
    void testLowFoodWarning() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("bread")).thenReturn(2);
        Mockito.when(inventory.countMatchingTarget("food")).thenReturn(1);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoFoodSupplyMonitor.FoodSupplyStatus status = new AutoFoodSupplyMonitor().checkFoodSupply(companion);

        assertEquals(AutoFoodSupplyMonitor.FoodLevel.LOW, status.level());
        assertEquals("food:status:low:count=3", status.statusCode());
    }
}
