package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class EquipmentManagerTest {

    @Test
    void testToolDurability() {
        EquipmentManager manager = new EquipmentManager();
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamage(150);

        assertEquals(0.4D, manager.getToolDurability(tool), 1.0E-9D);
    }

    @Test
    void testToolLowAlert() {
        EquipmentManager manager = new EquipmentManager();
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamage(tool.getMaxDamage() - 5);
        assertEquals("dig:tool_low:pickaxe:5", manager.checkToolLow(tool));

        ItemStack healthy = new ItemStack(Items.IRON_PICKAXE);
        healthy.setDamage(healthy.getMaxDamage() - 6);
        assertNull(manager.checkToolLow(healthy));
    }

    @Test
    void testBestToolSelection() {
        assertEquals("pickaxe", EquipmentManager.selectBestToolId("stone"));
        assertEquals("shovel", EquipmentManager.selectBestToolId("dirt"));
        assertEquals("axe", EquipmentManager.selectBestToolId("oak_log"));
    }

    @Test
    void testAutoSwap() {
        EquipmentManager manager = new EquipmentManager();
        ItemStack current = new ItemStack(Items.IRON_PICKAXE);
        current.setDamage(current.getMaxDamage() - 5);
        ItemStack candidate = new ItemStack(Items.DIAMOND_PICKAXE);

        assertTrue(manager.autoSwapTool(current, List.of(candidate)).isPresent());
        assertFalse(manager.autoSwapTool(new ItemStack(Items.IRON_PICKAXE), List.of(candidate)).isPresent());
    }

    @Test
    void testUpgradeDetection() {
        EquipmentManager manager = new EquipmentManager();
        assertEquals(
            "equip:upgrade:diamond_pickaxe",
            manager.detectUpgrade(new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.DIAMOND_PICKAXE))
        );
        assertEquals("", manager.detectUpgrade(new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.STONE_PICKAXE)));
    }

    @Test
    void testEquipmentUpgradeEvaluation() {
        EquipmentManager manager = new EquipmentManager();
        ItemStack current = new ItemStack(Items.STONE_PICKAXE);
        current.setDamage(current.getMaxDamage() - 20);
        ItemStack candidate = new ItemStack(Items.IRON_PICKAXE);

        assertTrue(manager.evaluateEquipmentUpgrade(current, candidate));
        assertFalse(manager.evaluateEquipmentUpgrade(candidate, current));
        assertFalse(manager.evaluateEquipmentUpgrade(new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_PICKAXE)));
    }
}
