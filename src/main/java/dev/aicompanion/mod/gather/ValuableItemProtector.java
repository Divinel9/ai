package dev.aicompanion.mod.gather;

import net.minecraft.item.ItemStack;

final class ValuableItemProtector {
    static final String VALUABLE_DIAMOND = "minecraft:diamond";
    static final String VALUABLE_EMERALD = "minecraft:emerald";
    static final String VALUABLE_NETHERITE = "minecraft:netherite_ingot";
    static final int STORE_THRESHOLD_EMPTY_SLOTS = 5;

    boolean isValuable(ItemStack item) {
        if (item == null || item.isEmpty()) {
            return false;
        }
        String itemId = net.minecraft.registry.Registries.ITEM.getId(item.getItem()).toString();
        return VALUABLE_DIAMOND.equals(itemId)
            || VALUABLE_EMERALD.equals(itemId)
            || VALUABLE_NETHERITE.equals(itemId)
            || item.hasEnchantments();
    }

    boolean shouldStoreImmediately(ItemStack item, int emptySlots) {
        return isValuable(item) && emptySlots <= STORE_THRESHOLD_EMPTY_SLOTS;
    }
}
