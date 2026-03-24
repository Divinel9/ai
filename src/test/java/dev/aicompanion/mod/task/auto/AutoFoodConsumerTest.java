package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoFoodConsumerTest {
    @Test
    void testBestFoodSelected() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("golden_carrot")).thenReturn(1);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        assertEquals(Items.GOLDEN_CARROT, new AutoFoodConsumer().selectFood(companion, 10).orElseThrow().getItem());
    }
}
