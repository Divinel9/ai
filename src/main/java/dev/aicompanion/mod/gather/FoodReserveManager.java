package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.item.ItemStack;

final class FoodReserveManager {
    static final int MIN_FOOD_RESERVE = 10;
    static final int FOOD_WARNING_THRESHOLD = 5;
    static final int FOOD_CRITICAL_THRESHOLD = 2;
    static final int FOOD_STEAK_QUALITY = 8;
    static final int FOOD_BREAD_QUALITY = 5;
    static final int FOOD_APPLE_QUALITY = 4;
    static final int FOOD_POTATO_QUALITY = 3;

    String checkFoodReserve(List<ItemStack> inventory) {
        int total = inventory == null ? 0 : inventory.stream().mapToInt(ItemStack::getCount).sum();
        String status = total <= FOOD_CRITICAL_THRESHOLD ? "critical" : (total <= FOOD_WARNING_THRESHOLD ? "warning" : (total < MIN_FOOD_RESERVE ? "low" : "ok"));
        return "gather:food_reserve:count=" + total + ":status=" + status;
    }

    List<ItemStack> rankFoodQuality(List<ItemStack> foodItems) {
        if (foodItems == null || foodItems.isEmpty()) {
            return List.of();
        }
        return foodItems.stream()
            .sorted(Comparator
                .comparingInt((ItemStack stack) -> quality(id(stack))).reversed()
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()))
            .map(ItemStack::copy)
            .toList();
    }

    private int quality(String itemId) {
        return switch (normalize(itemId)) {
            case "cooked_beef", "steak" -> FOOD_STEAK_QUALITY;
            case "bread" -> FOOD_BREAD_QUALITY;
            case "apple" -> FOOD_APPLE_QUALITY;
            case "potato", "baked_potato" -> FOOD_POTATO_QUALITY;
            default -> 1;
        };
    }

    private static String id(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "" : net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
