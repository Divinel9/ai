package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

// TODO: Replace hardcoded RECIPES map with RecipeManager lookup at runtime.
// Use world.getRecipeManager().listAllOfType(RecipeType.CRAFTING) to populate dynamically.
// Ingredient lists can be extracted from ShapedRecipe/ShapelessRecipe instances.
public final class KnowledgeCraftingDB {
    private static final Map<String, CraftingRecipe> RECIPES = new HashMap<>();

    static {
        add("wooden_pickaxe", new CraftingRecipe("wooden_pickaxe", List.of("oak_planks x3", "stick x2"), "Crafting Table", "Mine stone-tier blocks"));
        add("stone_pickaxe", new CraftingRecipe("stone_pickaxe", List.of("cobblestone x3", "stick x2"), "Crafting Table", "Mine iron-tier blocks"));
        add("iron_pickaxe", new CraftingRecipe("iron_pickaxe", List.of("iron_ingot x3", "stick x2"), "Crafting Table", "Mine diamond-tier blocks"));
        add("diamond_pickaxe", new CraftingRecipe("diamond_pickaxe", List.of("diamond x3", "stick x2"), "Crafting Table", "Mine obsidian and netherite-tier blocks"));
        add("crafting_table", new CraftingRecipe("crafting_table", List.of("oak_planks x4"), "Inventory", "3x3 crafting grid"));
        add("furnace", new CraftingRecipe("furnace", List.of("cobblestone x8"), "Crafting Table", "Smelt ores and cook food"));
        add("chest", new CraftingRecipe("chest", List.of("oak_planks x8"), "Crafting Table", "27 slots of storage"));
        add("iron_sword", new CraftingRecipe("iron_sword", List.of("iron_ingot x2", "stick x1"), "Crafting Table", "6 attack damage"));
        add("diamond_sword", new CraftingRecipe("diamond_sword", List.of("diamond x2", "stick x1"), "Crafting Table", "7 attack damage"));
        add("shield", new CraftingRecipe("shield", List.of("iron_ingot x1", "oak_planks x6"), "Crafting Table", "Block attacks"));
        add("bow", new CraftingRecipe("bow", List.of("stick x3", "string x3"), "Crafting Table", "Ranged weapon"));
        add("arrow", new CraftingRecipe("arrow", List.of("flint x1", "stick x1", "feather x1"), "Crafting Table", "Ammunition for bows"));
        add("torch", new CraftingRecipe("torch", List.of("coal x1", "stick x1"), "Inventory", "Light source, prevents mob spawning"));
        add("bed", new CraftingRecipe("bed", List.of("wool x3", "oak_planks x3"), "Crafting Table", "Set spawn point, sleep through night"));
        add("enchanting_table", new CraftingRecipe("enchanting_table", List.of("book x1", "diamond x2", "obsidian x4"), "Crafting Table", "Enchant items"));
        add("anvil", new CraftingRecipe("anvil", List.of("iron_block x3", "iron_ingot x4"), "Crafting Table", "Repair and rename items"));
        add("brewing_stand", new CraftingRecipe("brewing_stand", List.of("blaze_rod x1", "cobblestone x3"), "Crafting Table", "Brew potions"));
        add("iron_armor_set", new CraftingRecipe("iron_armor_set", List.of("iron_ingot x24"), "Crafting Table", "Full iron protection"));
        add("diamond_armor_set", new CraftingRecipe("diamond_armor_set", List.of("diamond x24"), "Crafting Table", "Full diamond protection"));
        add("bucket", new CraftingRecipe("bucket", List.of("iron_ingot x3"), "Crafting Table", "Carry water, lava, or milk"));
    }

    public Optional<CraftingRecipe> lookupByOutput(String outputName) {
        try {
            return Optional.ofNullable(RECIPES.get(outputName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeCraftingDB.lookupByOutput failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<CraftingRecipe> lookupByIngredient(String ingredient) {
        try {
            String lower = ingredient.toLowerCase(Locale.ROOT);
            List<CraftingRecipe> results = new ArrayList<>();
            for (CraftingRecipe recipe : RECIPES.values()) {
                for (String ing : recipe.ingredients()) {
                    if (ing.toLowerCase(Locale.ROOT).contains(lower)) {
                        results.add(recipe);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeCraftingDB.lookupByIngredient failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (CraftingRecipe recipe : RECIPES.values()) {
                if (recipe.output().contains(lower) || recipe.notes().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add("Recipe: " + recipe.output() + " = " + String.join(" + ", recipe.ingredients())
                        + " (" + recipe.station() + ") - " + recipe.notes());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeCraftingDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int recipeCount() {
        return RECIPES.size();
    }

    private static void add(String key, CraftingRecipe recipe) {
        RECIPES.put(key, recipe);
    }

    public record CraftingRecipe(String output, List<String> ingredients, String station, String notes) {}
}
