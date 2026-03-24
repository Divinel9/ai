package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class InventoryControllerRuntimePolicyTest {

    @Test
    void inventoryFullRedirectPrefersContainerStatus() {
        assertEquals("dig:inventory_full:container", InventoryController.checkInventoryFullForTest(2, true));
        assertEquals("dig:inventory_full", InventoryController.checkInventoryFullForTest(2, false));
        assertEquals("dig:inventory_ok", InventoryController.checkInventoryFullForTest(5, true));
    }

    @Test
    void discardPolicyOnlyDropsLowValueOverflow() {
        assertTrue(InventoryController.shouldDiscardForTest("cobblestone", 128));
        assertFalse(InventoryController.shouldDiscardForTest("cobblestone", 127));
        assertTrue(InventoryController.shouldDiscardForTest("gravel", 64));
    }

    @Test
    void bestToolSelectionUsesEquipmentManagerRules() {
        assertEquals("pickaxe", InventoryController.bestToolForBlockForTest("deepslate_diamond_ore"));
        assertEquals("shovel", InventoryController.bestToolForBlockForTest("sand"));
        assertEquals("axe", InventoryController.bestToolForBlockForTest("spruce_log"));
    }

    @Test
    void discardPolicyExposesThresholds() {
        Map<String, Integer> policy = new InventoryController().getDiscardPolicy();
        assertEquals(128, policy.get("cobblestone"));
        assertEquals(64, policy.get("dirt"));
        assertEquals(64, policy.get("gravel"));
    }

    @Test
    void categorizeInventoryGroupsCombatBuildAndFood() {
        InventoryController controller = new InventoryController();
        controller.add(new ItemStack(Items.IRON_SWORD));
        controller.add(new ItemStack(Items.BREAD, 2));
        controller.add(new ItemStack(Items.COBBLESTONE, 8));

        Map<String, java.util.List<ItemStack>> categories = controller.categorizeInventory();
        assertEquals(1, categories.get("combat").size());
        assertEquals(1, categories.get("food").size());
        assertEquals(1, categories.get("build").size());
    }
}
