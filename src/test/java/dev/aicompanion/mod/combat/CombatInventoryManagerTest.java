package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatInventoryManager;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class CombatInventoryManagerTest {
    @Test
    void testInventoryPrioritize() {
        List<String> prioritized = new CombatInventoryManager().prioritizeInventoryNames(List.of(
            "dirt",
            "diamond"
        ));
        assertEquals("diamond", prioritized.getFirst());
    }

    @Test
    void testBestArmorSelection() {
        CombatInventoryManager manager = new CombatInventoryManager();
        List<ItemStack> equipped = manager.equipBestArmor(List.of(
            new ItemStack(Items.LEATHER_HELMET),
            new ItemStack(Items.DIAMOND_CHESTPLATE),
            new ItemStack(Items.IRON_BOOTS)
        ));
        assertEquals(3, equipped.size());
        assertTrue(equipped.getFirst().getItem().toString().contains("diamond_chestplate"));
    }

    @Test
    void testArmorScoreWithEnchant() {
        CombatInventoryManager manager = new CombatInventoryManager();
        assertTrue(
            manager.calculateArmorScore(new ItemStack(Items.DIAMOND_CHESTPLATE))
                > manager.calculateArmorScore(new ItemStack(Items.IRON_CHESTPLATE))
        );
    }
}
