package dev.aicompanion.mod.gather.inventory;

import java.util.List;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class EmergencyKit {
    public static final Set<String> EMERGENCY_ITEMS = Set.of("food", "torch", "weapon");

    private EmergencyKit() {
    }

    public static String checkEmergencyKit(List<ItemStack> inventory) {
        List<ItemStack> safeInventory = inventory == null ? List.of() : inventory;
        boolean hasFood = safeInventory.stream().anyMatch(stack -> stack.isOf(Items.BREAD) || stack.isOf(Items.COOKED_BEEF) || stack.isOf(Items.CARROT));
        if (!hasFood) {
            return "gather:emergency:food_needed";
        }
        boolean hasTorch = safeInventory.stream().anyMatch(stack -> stack.isOf(Items.TORCH));
        if (!hasTorch) {
            return "gather:emergency:torch_needed";
        }
        boolean hasWeapon = safeInventory.stream().anyMatch(stack -> stack.isOf(Items.IRON_SWORD) || stack.isOf(Items.BOW) || stack.isOf(Items.CROSSBOW));
        if (!hasWeapon) {
            return "gather:emergency:weapon_needed";
        }
        return "gather:emergency:ready";
    }
}
