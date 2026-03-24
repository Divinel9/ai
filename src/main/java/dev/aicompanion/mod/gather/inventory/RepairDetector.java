package dev.aicompanion.mod.gather.inventory;

import java.util.List;
import net.minecraft.item.ItemStack;

public final class RepairDetector {
    public static final float REPAIR_THRESHOLD_PERCENT = 0.25F;

    private RepairDetector() {
    }

    public static List<ItemStack> detectRepairableItems(List<ItemStack> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        return inventory.stream()
            .filter(stack -> stack != null && !stack.isEmpty() && stack.isDamageable())
            .filter(stack -> {
                int maxDamage = Math.max(1, stack.getMaxDamage());
                int remaining = Math.max(0, maxDamage - stack.getDamage());
                return ((float) remaining / (float) maxDamage) <= REPAIR_THRESHOLD_PERCENT;
            })
            .map(ItemStack::copy)
            .toList();
    }
}
