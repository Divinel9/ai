package dev.aicompanion.mod.gather.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class DuplicateToolCleanerTest {
    @Test
    void keepsOnlyBestTierToolPerType() {
        List<ItemStack> cleaned = DuplicateToolCleaner.cleanDuplicateTools(List.of(
            new ItemStack(Items.STONE_PICKAXE),
            new ItemStack(Items.DIAMOND_PICKAXE),
            new ItemStack(Items.WOODEN_AXE),
            new ItemStack(Items.IRON_AXE)
        ));

        assertEquals(2, cleaned.size());
        assertEquals(Items.DIAMOND_PICKAXE, cleaned.getFirst().getItem());
    }
}
