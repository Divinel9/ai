package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class InventoryOrganizerTest {
    private final InventoryOrganizer organizer = new InventoryOrganizer();

    @Test
    void testSlotOptimization() {
        List<ItemStack> optimized = this.organizer.optimizeSlots(List.of(
            new ItemStack(Items.BREAD, 3),
            new ItemStack(Items.IRON_PICKAXE, 1),
            new ItemStack(Items.COBBLESTONE, 16),
            new ItemStack(Items.COBBLESTONE, 48)
        ));

        assertEquals("iron_pickaxe", id(optimized.getFirst()));
        assertEquals("cobblestone", id(optimized.get(1)));
        assertEquals(64, optimized.get(1).getCount());
    }

    @Test
    void testStackConsolidation() {
        List<ItemStack> consolidated = this.organizer.consolidateStacks(List.of(
            new ItemStack(Items.COBBLESTONE, 16),
            new ItemStack(Items.COBBLESTONE, 32),
            new ItemStack(Items.COBBLESTONE, 16)
        ));

        assertEquals(1, consolidated.size());
        assertEquals(64, consolidated.getFirst().getCount());
    }

    @Test
    void testAutoOrganizeTrigger() {
        assertEquals(true, this.organizer.shouldAutoOrganize(3, 0L, 2400L));
        assertEquals(false, this.organizer.shouldAutoOrganize(4, 0L, 2400L));
        assertEquals(false, this.organizer.shouldAutoOrganize(2, 2000L, 2400L));
    }

    private static String id(ItemStack stack) {
        return net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }
}
