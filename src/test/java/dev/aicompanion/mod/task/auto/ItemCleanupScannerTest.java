package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class ItemCleanupScannerTest {
    @Test
    void testDroppedItemsFound() {
        ItemEntity liveItem = Mockito.mock(ItemEntity.class);
        Mockito.when(liveItem.isAlive()).thenReturn(true);
        Mockito.when(liveItem.getStack()).thenReturn(new ItemStack(Items.COBBLESTONE, 4));
        ItemEntity emptyItem = Mockito.mock(ItemEntity.class);
        Mockito.when(emptyItem.isAlive()).thenReturn(true);
        Mockito.when(emptyItem.getStack()).thenReturn(ItemStack.EMPTY);

        assertEquals(1, new ItemCleanupScanner().filterDroppedItems(List.of(liveItem, emptyItem)).size());
    }
}
