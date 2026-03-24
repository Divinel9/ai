package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoMapUserTest {
    @Test
    void testMapCenterExtracted() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("map")).thenReturn(1);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        ItemStack stack = new ItemStack(Items.FILLED_MAP);
        NbtCompound customData = new NbtCompound();
        customData.putInt("MapCenterX", 128);
        customData.putInt("MapCenterZ", -64);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(customData));

        AutoMapUser mapUser = new AutoMapUser();

        assertTrue(mapUser.hasMap(companion));
        assertEquals(new BlockPos(128, 0, -64), mapUser.getMapCenter(stack).orElseThrow());
    }
}
