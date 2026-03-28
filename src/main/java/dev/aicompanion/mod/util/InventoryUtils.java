package dev.aicompanion.mod.util;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
public final class InventoryUtils {
    private InventoryUtils() {}
    public static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "" : Registries.ITEM.getId(stack.getItem()).getPath();
    }
    public static boolean isFood(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem().getComponents() != null;
    }
    // TODO: Replace string-matching isTool with instanceof MiningToolItem check via Registries.ITEM.get().
    public static boolean isTool(String itemId) {
        return itemId.contains("pickaxe") || itemId.contains("axe") || itemId.contains("shovel") || itemId.contains("hoe");
    }
    public static boolean isWeapon(String itemId) {
        return itemId.contains("sword") || itemId.contains("bow") || itemId.contains("crossbow");
    }
    public static boolean isArmor(String itemId) {
        return itemId.contains("helmet") || itemId.contains("chestplate") || itemId.contains("leggings") || itemId.contains("boots");
    }
}
