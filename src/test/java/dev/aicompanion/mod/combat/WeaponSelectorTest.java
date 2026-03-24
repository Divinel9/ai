package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.WeaponSelector;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class WeaponSelectorTest {
    @Test
    void testWeaponSelection() {
        WeaponSelector selector = new WeaponSelector();
        String selected = selector.selectBestWeaponName(
            "zombie",
            List.of(
                new WeaponSelector.WeaponOption("wooden_sword", 1.0D),
                new WeaponSelector.WeaponOption("bow", 1.0D)
            )
        );
        assertEquals("wooden_sword", selected);
    }

    @Test
    void testEnemyTypeWeaponSelection() {
        WeaponSelector selector = new WeaponSelector();
        String undeadChoice = selector.selectBestWeaponName(
            "undead",
            List.of(
                new WeaponSelector.WeaponOption("stone_sword", 1.0D),
                new WeaponSelector.WeaponOption("iron_axe", 1.0D)
            )
        );
        String spiderChoice = selector.selectBestWeaponName(
            "spider",
            List.of(
                new WeaponSelector.WeaponOption("iron_axe", 1.0D),
                new WeaponSelector.WeaponOption("diamond_sword", 1.0D)
            )
        );
        assertEquals("iron_axe", undeadChoice);
        assertEquals("diamond_sword", spiderChoice);
    }

    @Test
    void testWeaponSwitchCooldown() {
        WeaponSelector selector = new WeaponSelector();
        assertFalse(selector.canSwitchWeapon(10L, 25L));
        assertTrue(selector.canSwitchWeapon(10L, 30L));
    }

    @Test
    void testLowDurabilitySwitch() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamage((int) Math.floor(sword.getMaxDamage() * 0.95D));
        assertTrue(new WeaponSelector().shouldSwitchDueToLowDurability(sword));
    }
}
