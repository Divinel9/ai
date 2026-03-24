package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoArrowCrafterTest {
    @Test
    void testLowArrowsCraftTriggered() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("arrow")).thenReturn(4);
        Mockito.when(inventory.countMatchingTarget("flint")).thenReturn(2);
        Mockito.when(inventory.countMatchingTarget("stick")).thenReturn(2);
        Mockito.when(inventory.countMatchingTarget("feather")).thenReturn(2);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoArrowCrafter crafter = new AutoArrowCrafter();

        assertTrue(crafter.shouldCraftArrows(companion));
        assertEquals(8, crafter.calculateCraftableArrows(companion));
    }
}
