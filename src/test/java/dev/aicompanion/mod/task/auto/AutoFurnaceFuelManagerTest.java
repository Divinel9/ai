package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoFurnaceFuelManagerTest {
    @Test
    void testCoalSelectedAsFuel() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("coal")).thenReturn(3);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        assertEquals(Items.COAL, new AutoFurnaceFuelManager().selectFuel(companion).orElseThrow().getItem());
    }
}
