package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoInventoryOrganizerTest {
    @Test
    void testToolsGrouped() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("pickaxe")).thenReturn(1);
        Mockito.when(inventory.countMatchingTarget("axe")).thenReturn(1);
        Mockito.when(inventory.countMatchingTarget("shovel")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("sword")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("ore")).thenReturn(4);
        Mockito.when(inventory.countMatchingTarget("ingot")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("cobblestone")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("wood")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("bread")).thenReturn(3);
        Mockito.when(inventory.countMatchingTarget("food")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("torch")).thenReturn(8);
        Mockito.when(inventory.countMatchingTarget("bucket")).thenReturn(0);
        Mockito.when(inventory.countMatchingTarget("map")).thenReturn(0);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoInventoryOrganizer.OrganizationResult result = new AutoInventoryOrganizer().organize(companion);

        assertEquals(2, result.categoryTotals().get("tools"));
        assertEquals(4, result.categoryTotals().get("resources"));
    }
}
