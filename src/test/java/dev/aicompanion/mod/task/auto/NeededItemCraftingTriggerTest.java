package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class NeededItemCraftingTriggerTest {
    @Test
    void testTorchCraftingTriggered() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("torch")).thenReturn(1);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        assertEquals("torch", new NeededItemCraftingTrigger().checkNeededCrafting(companion, List.of("torch", "bread")).orElseThrow());
    }
}
