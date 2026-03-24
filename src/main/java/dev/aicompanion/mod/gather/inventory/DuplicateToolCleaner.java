package dev.aicompanion.mod.gather.inventory;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class DuplicateToolCleaner {
    private DuplicateToolCleaner() {
    }

    public static List<ItemStack> cleanDuplicateTools(List<ItemStack> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        Map<String, ItemStack> bestByToolType = new LinkedHashMap<>();
        for (ItemStack stack : inventory) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            String toolType = toolType(itemId);
            if (toolType.isBlank()) {
                continue;
            }
            ItemStack currentBest = bestByToolType.get(toolType);
            if (currentBest == null || toolRank(stack) > toolRank(currentBest)) {
                bestByToolType.put(toolType, stack.copy());
            }
        }
        return bestByToolType.values().stream()
            .sorted(Comparator.comparingInt(DuplicateToolCleaner::toolRank).reversed())
            .toList();
    }

    private static String toolType(String itemId) {
        String normalized = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        if (normalized.endsWith("_pickaxe")) {
            return "pickaxe";
        }
        if (normalized.endsWith("_axe")) {
            return "axe";
        }
        if (normalized.endsWith("_shovel")) {
            return "shovel";
        }
        return "";
    }

    private static int toolRank(ItemStack stack) {
        String normalized = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("netherite")) return 5;
        if (normalized.startsWith("diamond")) return 4;
        if (normalized.startsWith("iron")) return 3;
        if (normalized.startsWith("stone")) return 2;
        if (normalized.startsWith("wooden")) return 1;
        return 0;
    }
}
