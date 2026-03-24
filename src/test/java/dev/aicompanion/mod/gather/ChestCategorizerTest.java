package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ChestCategorizerTest {
    private final ChestCategorizer categorizer = new ChestCategorizer();

    @Test
    void testChestCategorization() {
        String category = this.categorizer.categorizeChest(
            BlockPos.ORIGIN,
            List.of(new ItemStack(Items.DIAMOND, 48), new ItemStack(Items.EMERALD, 8))
        );

        assertEquals(ChestCategorizer.CATEGORY_VALUABLES, category);
    }

    @Test
    void testChestCategoryMemory() {
        MemorySystem memory = new MemorySystem();
        BlockPos chest = new BlockPos(3, 64, 3);

        this.categorizer.rememberChestCategory(chest, ChestCategorizer.CATEGORY_BLOCKS, memory);

        assertEquals("chest.blocks", memory.findChestCategory(chest).orElseThrow());
        assertEquals(chest, memory.findKnownChestsByCategory("chest.blocks", BlockPos.ORIGIN, 16.0D).getFirst());
    }
}
