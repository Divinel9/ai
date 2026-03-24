package dev.aicompanion.mod.gather.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class RepairDetectorTest {
    @Test
    void detectsLowDurabilityToolsForRepair() {
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamage(tool.getMaxDamage() - Math.round(tool.getMaxDamage() * 0.20F));

        List<ItemStack> repairable = RepairDetector.detectRepairableItems(List.of(tool));

        assertEquals(1, repairable.size());
        assertEquals(Items.IRON_PICKAXE, repairable.getFirst().getItem());
    }
}
