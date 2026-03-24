package dev.aicompanion.mod.gather.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class EmergencyKitTest {
    @Test
    void reportsMissingFoodFirst() {
        String status = EmergencyKit.checkEmergencyKit(List.of(new ItemStack(Items.TORCH, 4), new ItemStack(Items.IRON_SWORD, 1)));

        assertEquals("gather:emergency:food_needed", status);
    }
}
