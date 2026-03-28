package dev.aicompanion.mod.gather.crafting;

import dev.aicompanion.mod.gather.CraftingRecipeResolver;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RecipeMaterialCalculator {
    // Kept as last-resort fallback for items not covered by CraftingRecipeResolver.
    // Lookup order: CraftingRecipeResolver (RecipeGraphBuilder → resolver fallback) → RECIPES.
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

        // 1. Delegate to CraftingRecipeResolver only when RecipeGraphBuilder is active
        //    (returns null in unit test context, avoiding CraftingRecipeResolver's
        //    static initializer which requires Minecraft Bootstrap).
        try {
            dev.aicompanion.mod.data.RecipeGraphBuilder graphBuilder =
                    dev.aicompanion.mod.data.RecipeGraphBuilder.getInstance();
            if (graphBuilder != null) {
                CraftingRecipeResolver resolver = new CraftingRecipeResolver();
                CraftingRecipeResolver.ResolveResult result = resolver.findRecipe(targetItem);
                if (result.found() && result.recipe() != null) {
                    Map<String, Integer> materials = new LinkedHashMap<>();
                    for (Map.Entry<net.minecraft.item.Item, Integer> ing :
                            result.recipe().ingredients().entrySet()) {
                        try {
                            String itemId = net.minecraft.registry.Registries.ITEM
                                    .getId(ing.getKey()).getPath();
                            materials.put(itemId, ing.getValue() * count);
                        } catch (Exception ignored) {}
                    }
                    if (!materials.isEmpty()) {
                        return Map.copyOf(materials);
                    }
                }
            }
        } catch (Exception ignored) {
            // Unexpected error — fall through to local map
        }

        // 2. Fallback: local RECIPES map
        Map<String, Integer> recipe = RECIPES.get(targetItem);
        if (recipe == null) {
            return Map.of();
        }
        Map<String, Integer> materials = new LinkedHashMap<>();
        recipe.forEach((itemId, amount) -> materials.put(itemId, amount * count));
        return materials;
    }

    public static boolean supportsRecipe(String targetItem) {
        if (targetItem == null) return false;
        // 1. Check CraftingRecipeResolver only when RecipeGraphBuilder is active
        try {
            dev.aicompanion.mod.data.RecipeGraphBuilder graphBuilder =
                    dev.aicompanion.mod.data.RecipeGraphBuilder.getInstance();
            if (graphBuilder != null) {
                CraftingRecipeResolver resolver = new CraftingRecipeResolver();
                CraftingRecipeResolver.ResolveResult result = resolver.findRecipe(targetItem);
                if (result.found()) return true;
            }
        } catch (Exception ignored) {}
        // 2. Fallback: local map
        return RECIPES.containsKey(targetItem);
    }
}
