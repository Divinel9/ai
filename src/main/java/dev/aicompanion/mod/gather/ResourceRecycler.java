package dev.aicompanion.mod.gather;

import net.minecraft.item.ItemStack;

final class ResourceRecycler {
    static final float RECYCLE_DURABILITY_THRESHOLD = 0.05F;

    boolean canRecycle(ItemStack item) {
        if (item == null || item.isEmpty() || !item.isDamageable() || item.getMaxDamage() <= 0) {
            return false;
        }
        int remaining = Math.max(0, item.getMaxDamage() - item.getDamage());
        return remaining / (float) item.getMaxDamage() <= RECYCLE_DURABILITY_THRESHOLD;
    }
}
