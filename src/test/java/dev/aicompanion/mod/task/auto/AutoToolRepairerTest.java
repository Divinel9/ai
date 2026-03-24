package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoToolRepairerTest {
    @Test
    void testPickaxeRepairPlanned() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("pickaxe")).thenReturn(1);
        Mockito.when(inventory.countMatchingTarget("anvil")).thenReturn(1);
        Mockito.when(inventory.countMatchingTarget("ingot")).thenReturn(3);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoToolRepairer.RepairAction action = new AutoToolRepairer().planRepair(companion).orElseThrow();

        assertEquals("pickaxe", action.toolType());
        assertEquals(3, action.materialCount());
    }
}
