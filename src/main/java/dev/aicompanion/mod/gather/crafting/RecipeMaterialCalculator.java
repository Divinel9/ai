package dev.aicompanion.mod.gather.crafting;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RecipeMaterialCalculator {
    // TODO: Replace hardcoded RECIPES with RecipeManager lookup (fourth copy of recipe data).
    private static final Map<String, Map<String, Integer>> RECIPES = Map.of(
        "diamond_pickaxe", Map.of("diamond", 3, "stick", 2),
        "stone_pickaxe", Map.of("cobblestone", 3, "stick", 2),
        "stone_axe", Map.of("cobblestone", 3, "stick", 2),
        "torch", Map.of("coal", 1, "stick", 1)
    );

    private RecipeMaterialCalculator() {
    }

    public static Map<String, Integer> calculateMaterials(String targetItem, int count) {
        if (targetItem == null || targetItem.isBlank() || count <= 0) {
            return Map.of();
        }
        Map<String, Integer> recipe = RECIPES.get(targetItem);
        if (recipe == null) {
            return Map.of();
        }
        Map<String, Integer> materials = new LinkedHashMap<>();
        recipe.forEach((itemId, amount) -> materials.put(itemId, amount * count));
        return materials;
    }

    public static boolean supportsRecipe(String targetItem) {
        return targetItem != null && RECIPES.containsKey(targetItem);
    }
}
