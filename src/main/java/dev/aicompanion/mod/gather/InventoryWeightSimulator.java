package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.item.ItemStack;

final class InventoryWeightSimulator {
    static final float WEIGHT_BLOCK = 1.0F;
    static final float WEIGHT_INGOT = 0.5F;
    static final float WEIGHT_FOOD = 0.3F;
    static final float WEIGHT_TOOL = 2.0F;
    static final float MAX_WEIGHT = 100.0F;
    static final float SPEED_PENALTY_START_PCT = 0.7F;
    static final float MAX_SPEED_PENALTY = 0.3F;

    float calculateWeight(List<ItemStack> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return 0.0F;
        }
        float total = 0.0F;
        for (ItemStack stack : inventory) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            total += weightFor(stack) * stack.getCount();
        }
        return Math.min(MAX_WEIGHT, total);
    }

    float getSpeedPenalty(float currentWeight, float maxWeight) {
        float safeMax = maxWeight <= 0.0F ? MAX_WEIGHT : maxWeight;
        float ratio = Math.max(0.0F, Math.min(1.0F, currentWeight / safeMax));
        if (ratio <= SPEED_PENALTY_START_PCT) {
            return 0.0F;
        }
        float normalized = (ratio - SPEED_PENALTY_START_PCT) / (1.0F - SPEED_PENALTY_START_PCT);
        return Math.min(MAX_SPEED_PENALTY, normalized * MAX_SPEED_PENALTY);
    }

    private float weightFor(ItemStack stack) {
        String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
        if (itemId.endsWith("_ingot") || itemId.equals("coal")) {
            return WEIGHT_INGOT;
        }
        if (itemId.contains("bread") || itemId.contains("cooked_") || itemId.contains("apple") || itemId.contains("potato")) {
            return WEIGHT_FOOD;
        }
        if (itemId.contains("pickaxe") || itemId.contains("axe") || itemId.contains("shovel") || itemId.contains("sword")) {
            return WEIGHT_TOOL;
        }
        return WEIGHT_BLOCK;
    }
}
