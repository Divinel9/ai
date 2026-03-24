package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.ItemStack;

final class ToolCraftingPrioritizer {
    static final int TOOL_PRIORITY_PICKAXE = 100;
    static final int TOOL_PRIORITY_SWORD = 90;
    static final int TOOL_PRIORITY_AXE = 70;
    static final int TOOL_PRIORITY_SHOVEL = 50;
    private static final Map<String, String> DEFAULT_TOOL_RECIPES = Map.of(
        "pickaxe", "stone_pickaxe",
        "axe", "stone_axe",
        "shovel", "stone_shovel"
    );

    String prioritizeToolCrafting(List<ItemStack> currentTools, Map<String, Integer> availableMaterials) {
        boolean hasPickaxe = hasTool(currentTools, "pickaxe");
        boolean hasAxe = hasTool(currentTools, "axe");
        boolean hasShovel = hasTool(currentTools, "shovel");
        return List.of("pickaxe", "axe", "shovel").stream()
            .filter(tool -> needsTool(tool, hasPickaxe, hasAxe, hasShovel))
            .filter(tool -> canCraft(DEFAULT_TOOL_RECIPES.get(tool), availableMaterials))
            .max(Comparator.comparingInt(this::priority))
            .map(DEFAULT_TOOL_RECIPES::get)
            .orElse("");
    }

    private boolean canCraft(String itemId, Map<String, Integer> materials) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        Map<String, Integer> required = new CraftingMaterialCalculator().calculateRequired(itemId, 1);
        if (required.isEmpty()) {
            return false;
        }
        return required.entrySet().stream().allMatch(entry -> materials.getOrDefault(entry.getKey(), 0) >= entry.getValue());
    }

    private boolean hasTool(List<ItemStack> currentTools, String suffix) {
        return currentTools != null && currentTools.stream().anyMatch(stack -> normalize(id(stack)).endsWith(suffix));
    }

    private boolean needsTool(String tool, boolean hasPickaxe, boolean hasAxe, boolean hasShovel) {
        return switch (tool) {
            case "pickaxe" -> !hasPickaxe;
            case "axe" -> !hasAxe;
            case "shovel" -> !hasShovel;
            default -> false;
        };
    }

    private int priority(String tool) {
        return switch (tool) {
            case "pickaxe" -> TOOL_PRIORITY_PICKAXE;
            case "sword" -> TOOL_PRIORITY_SWORD;
            case "axe" -> TOOL_PRIORITY_AXE;
            case "shovel" -> TOOL_PRIORITY_SHOVEL;
            default -> 0;
        };
    }

    private static String id(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "" : net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
