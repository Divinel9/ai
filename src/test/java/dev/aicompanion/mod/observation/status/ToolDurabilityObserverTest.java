package dev.aicompanion.mod.observation.status;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class ToolDurabilityObserverTest {
    @Test
    void testLowDurabilityWarning() {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.setDamage(pickaxe.getMaxDamage() - 5);
        var status = ToolDurabilityObserver.createStatus(pickaxe);
        assertTrue(status.isPresent());
        assertTrue(status.get().warning());
    }
}
