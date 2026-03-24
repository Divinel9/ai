package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class ResourceRecyclerTest {

    @Test
    void testRecycleEligibility() {
        ResourceRecycler recycler = new ResourceRecycler();
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamage((int) (worn.getMaxDamage() * 0.97F));
        ItemStack healthy = new ItemStack(Items.IRON_PICKAXE);
        healthy.setDamage((int) (healthy.getMaxDamage() * 0.20F));

        assertTrue(recycler.canRecycle(worn));
        assertFalse(recycler.canRecycle(healthy));
        assertFalse(recycler.canRecycle(new ItemStack(Items.COBBLESTONE, 1)));
    }
}
