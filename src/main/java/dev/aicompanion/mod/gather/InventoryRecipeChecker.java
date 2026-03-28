package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class InventoryRecipeChecker {
    public record SimpleRecipe(String output, Map<Item, Integer> ingredients, int priority) {}
    public record CraftableItem(String name, int maxCraftable, int priority, String statusCode) {}
    public record MissingReport(String recipe, Map<String, Integer> missing, String statusCode) {}

    // KNOWN_RECIPES is kept as a local fallback for listCraftable() enumeration.
    // checkMissing() delegates to CraftingRecipeResolver first (RecipeGraphBuilder → resolver fallback),
    // then falls back to this list. maxCraftable() also tries CraftingRecipeResolver first.
    private static final List<SimpleRecipe> KNOWN_RECIPES = List.of(
        new SimpleRecipe("crafting_table", Map.of(Items.OAK_PLANKS, 4), 90),
        new SimpleRecipe("stick", Map.of(Items.OAK_PLANKS, 2), 85),
        new SimpleRecipe("wooden_pickaxe", Map.of(Items.OAK_PLANKS, 3, Items.STICK, 2), 80),
        new SimpleRecipe("wooden_axe", Map.of(Items.OAK_PLANKS, 3, Items.STICK, 2), 75),
        new SimpleRecipe("wooden_sword", Map.of(Items.OAK_PLANKS, 2, Items.STICK, 1), 70),
        new SimpleRecipe("wooden_shovel", Map.of(Items.OAK_PLANKS, 1, Items.STICK, 2), 65),
        new SimpleRecipe("stone_pickaxe", Map.of(Items.COBBLESTONE, 3, Items.STICK, 2), 80),
        new SimpleRecipe("stone_axe", Map.of(Items.COBBLESTONE, 3, Items.STICK, 2), 75),
        new SimpleRecipe("stone_sword", Map.of(Items.COBBLESTONE, 2, Items.STICK, 1), 70),
        new SimpleRecipe("iron_pickaxe", Map.of(Items.IRON_INGOT, 3, Items.STICK, 2), 80),
        new SimpleRecipe("iron_sword", Map.of(Items.IRON_INGOT, 2, Items.STICK, 1), 70),
        new SimpleRecipe("iron_axe", Map.of(Items.IRON_INGOT, 3, Items.STICK, 2), 75),
        new SimpleRecipe("diamond_pickaxe", Map.of(Items.DIAMOND, 3, Items.STICK, 2), 80),
        new SimpleRecipe("diamond_sword", Map.of(Items.DIAMOND, 2, Items.STICK, 1), 70),
        new SimpleRecipe("diamond_axe", Map.of(Items.DIAMOND, 3, Items.STICK, 2), 75),
        new SimpleRecipe("iron_helmet", Map.of(Items.IRON_INGOT, 5), 60),
        new SimpleRecipe("iron_chestplate", Map.of(Items.IRON_INGOT, 8), 60),
        new SimpleRecipe("iron_leggings", Map.of(Items.IRON_INGOT, 7), 60),
        new SimpleRecipe("iron_boots", Map.of(Items.IRON_INGOT, 4), 60),
        new SimpleRecipe("diamond_helmet", Map.of(Items.DIAMOND, 5), 60),
        new SimpleRecipe("diamond_chestplate", Map.of(Items.DIAMOND, 8), 60),
        new SimpleRecipe("shield", Map.of(Items.IRON_INGOT, 1, Items.OAK_PLANKS, 6), 55),
        new SimpleRecipe("furnace", Map.of(Items.COBBLESTONE, 8), 88),
        new SimpleRecipe("chest", Map.of(Items.OAK_PLANKS, 8), 50),
        new SimpleRecipe("torch", Map.of(Items.COAL, 1, Items.STICK, 1), 85),
        new SimpleRecipe("bread", Map.of(Items.WHEAT, 3), 45),
        new SimpleRecipe("bucket", Map.of(Items.IRON_INGOT, 3), 50)
    );

    public List<CraftableItem> listCraftable(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        try {
            List<CraftableItem> craftable = new ArrayList<>();
            for (SimpleRecipe recipe : KNOWN_RECIPES) {
                int maxCraft = maxCraftable(inventory, recipe);
                if (maxCraft > 0) {
                    craftable.add(new CraftableItem(recipe.output(), maxCraft, recipe.priority(),
                        "recipe:craftable:item=" + recipe.output() + ":max=" + maxCraft));
                }
            }
            craftable.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
            return List.copyOf(craftable);
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<CraftableItem> suggestUsefulCrafts(Map<Item, Integer> inventory) {
        List<CraftableItem> all = listCraftable(inventory);
        return all.stream().filter(c -> c.priority() >= 70).toList();
    }

    public MissingReport checkMissing(Map<Item, Integer> inventory, String recipeName) {
        if (inventory == null || recipeName == null) {
            return new MissingReport(recipeName, Map.of(), "recipe:missing:invalid");
        }
        try {
            String normalized = recipeName.toLowerCase(Locale.ROOT);

            // 1. Delegate to CraftingRecipeResolver (RecipeGraphBuilder → resolver fallback)
            CraftingRecipeResolver resolver = new CraftingRecipeResolver();
            CraftingRecipeResolver.ResolveResult result = resolver.findRecipe(normalized);
            if (result.found() && result.recipe() != null) {
                Map<String, Integer> missing = new LinkedHashMap<>();
                for (Map.Entry<Item, Integer> ing : result.recipe().ingredients().entrySet()) {
                    int have = inventory.getOrDefault(ing.getKey(), 0);
                    int need = ing.getValue() - have;
                    if (need > 0) {
                        missing.put(itemName(ing.getKey()), need);
                    }
                }
                if (missing.isEmpty()) {
                    return new MissingReport(normalized, Map.of(), "recipe:missing:none");
                }
                return new MissingReport(normalized, Map.copyOf(missing),
                    "recipe:missing:item=" + normalized + ":count=" + missing.size());
            }

            // 2. Fallback: local KNOWN_RECIPES list
            for (SimpleRecipe recipe : KNOWN_RECIPES) {
                if (recipe.output().equals(normalized)) {
                    Map<String, Integer> missing = new LinkedHashMap<>();
                    for (Map.Entry<Item, Integer> ing : recipe.ingredients().entrySet()) {
                        int have = inventory.getOrDefault(ing.getKey(), 0);
                        int need = ing.getValue() - have;
                        if (need > 0) {
                            missing.put(itemName(ing.getKey()), need);
                        }
                    }
                    if (missing.isEmpty()) {
                        return new MissingReport(normalized, Map.of(), "recipe:missing:none");
                    }
                    return new MissingReport(normalized, Map.copyOf(missing),
                        "recipe:missing:item=" + normalized + ":count=" + missing.size());
                }
            }
            return new MissingReport(normalized, Map.of(), "recipe:missing:unknown_recipe");
        } catch (Exception e) {
            return new MissingReport(recipeName, Map.of(), "recipe:missing:error");
        }
    }

    int maxCraftable(Map<Item, Integer> inventory, SimpleRecipe recipe) {
        int maxCraft = Integer.MAX_VALUE;
        for (Map.Entry<Item, Integer> ing : recipe.ingredients().entrySet()) {
            int have = inventory.getOrDefault(ing.getKey(), 0);
            int perCraft = Math.max(1, ing.getValue());
            maxCraft = Math.min(maxCraft, have / perCraft);
        }
        return maxCraft == Integer.MAX_VALUE ? 0 : maxCraft;
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
