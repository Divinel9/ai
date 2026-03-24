package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoReturnOnFullTest {
    @Test
    void testReturnWhenTwoSlotsLeft() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.estimatedFreeCapacity()).thenReturn(2);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        assertTrue(new AutoReturnOnFull().shouldReturn(companion));
    }
}
