package dev.aicompanion.mod.gather.inventory;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class WeightPrioritizer {
    private WeightPrioritizer() {
    }

    public static List<ItemStack> prioritizeByWeight(List<ItemStack> inventory, int maxSlots) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        int safeMaxSlots = maxSlots <= 0 ? inventory.size() : maxSlots;
        return inventory.stream()
            .filter(stack -> stack != null && !stack.isEmpty())
            .sorted(Comparator.comparingDouble(WeightPrioritizer::weightScore).reversed())
            .limit(safeMaxSlots)
            .map(ItemStack::copy)
            .toList();
    }

    private static double weightScore(ItemStack stack) {
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        return itemValue(itemId) / (double) Math.max(1, stack.getMaxCount());
    }

    private static int itemValue(String itemId) {
        return switch (itemId) {
            case "diamond" -> 100;
            case "emerald" -> 80;
            case "netherite_scrap" -> 90;
            case "gold_ingot" -> 12;
            case "iron_ingot" -> 10;
            case "cobblestone" -> 1;
            default -> 5;
        };
    }
}
