package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.data.RecipeGraphBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

// TODO: Replace hardcoded RECIPES with RecipeManager lookup. Duplicate of CraftSkill.FALLBACK_RECIPES
// and KnowledgeCraftingDB — consolidate into a single registry-backed recipe resolver.
public final class CraftingRecipeResolver {
    public record Recipe(String output, Map<Item, Integer> ingredients) {}
    public record ResolveResult(String item, boolean found, Recipe recipe, String statusCode) {}
    public record ChainResult(List<Recipe> chain, Map<String, Integer> totalIngredients, String statusCode) {}
    public record AlternativeResult(String original, List<String> alternatives, String statusCode) {}

    private static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();

    static {
        reg("oak_planks", Map.of(Items.OAK_LOG, 1));
        reg("stick", Map.of(Items.OAK_PLANKS, 2));
        reg("crafting_table", Map.of(Items.OAK_PLANKS, 4));
        reg("furnace", Map.of(Items.COBBLESTONE, 8));
        reg("chest", Map.of(Items.OAK_PLANKS, 8));
        reg("torch", Map.of(Items.COAL, 1, Items.STICK, 1));
        reg("wooden_pickaxe", Map.of(Items.OAK_PLANKS, 3, Items.STICK, 2));
        reg("wooden_axe", Map.of(Items.OAK_PLANKS, 3, Items.STICK, 2));
        reg("wooden_sword", Map.of(Items.OAK_PLANKS, 2, Items.STICK, 1));
        reg("wooden_shovel", Map.of(Items.OAK_PLANKS, 1, Items.STICK, 2));
        reg("wooden_hoe", Map.of(Items.OAK_PLANKS, 2, Items.STICK, 2));
        reg("stone_pickaxe", Map.of(Items.COBBLESTONE, 3, Items.STICK, 2));
        reg("stone_axe", Map.of(Items.COBBLESTONE, 3, Items.STICK, 2));
        reg("stone_sword", Map.of(Items.COBBLESTONE, 2, Items.STICK, 1));
        reg("stone_shovel", Map.of(Items.COBBLESTONE, 1, Items.STICK, 2));
        reg("iron_pickaxe", Map.of(Items.IRON_INGOT, 3, Items.STICK, 2));
        reg("iron_axe", Map.of(Items.IRON_INGOT, 3, Items.STICK, 2));
        reg("iron_sword", Map.of(Items.IRON_INGOT, 2, Items.STICK, 1));
        reg("iron_shovel", Map.of(Items.IRON_INGOT, 1, Items.STICK, 2));
        reg("diamond_pickaxe", Map.of(Items.DIAMOND, 3, Items.STICK, 2));
        reg("diamond_axe", Map.of(Items.DIAMOND, 3, Items.STICK, 2));
        reg("diamond_sword", Map.of(Items.DIAMOND, 2, Items.STICK, 1));
        reg("iron_helmet", Map.of(Items.IRON_INGOT, 5));
        reg("iron_chestplate", Map.of(Items.IRON_INGOT, 8));
        reg("iron_leggings", Map.of(Items.IRON_INGOT, 7));
        reg("iron_boots", Map.of(Items.IRON_INGOT, 4));
        reg("diamond_helmet", Map.of(Items.DIAMOND, 5));
        reg("diamond_chestplate", Map.of(Items.DIAMOND, 8));
        reg("diamond_leggings", Map.of(Items.DIAMOND, 7));
        reg("diamond_boots", Map.of(Items.DIAMOND, 4));
        reg("shield", Map.of(Items.IRON_INGOT, 1, Items.OAK_PLANKS, 6));
        reg("bucket", Map.of(Items.IRON_INGOT, 3));
        reg("bread", Map.of(Items.WHEAT, 3));
    }

    private static void reg(String output, Map<Item, Integer> ingredients) {
        RECIPES.put(output, new Recipe(output, ingredients));
    }

    public ResolveResult findRecipe(String itemName) {
        if (itemName == null || itemName.isBlank()) {
            return new ResolveResult("", false, null, "recipe:resolve:invalid");
        }
        try {
            String normalized = itemName.trim().toLowerCase(Locale.ROOT);

            // First: try the live RecipeGraphBuilder (built from server RecipeManager)
            RecipeGraphBuilder graphBuilder = RecipeGraphBuilder.getInstance();
            if (graphBuilder != null && graphBuilder.isReady()) {
                var graphResult = graphBuilder.findRecipe(normalized);
                if (graphResult.isPresent()) {
                    RecipeGraphBuilder.RecipeNode node = graphResult.get();
                    // Convert RecipeNode to Recipe (Map<Item, Integer>)
                    Map<Item, Integer> ingredients = new LinkedHashMap<>();
                    for (RecipeGraphBuilder.RecipeIngredient ing : node.ingredients()) {
                        try {
                            net.minecraft.util.Identifier id = net.minecraft.util.Identifier.of("minecraft", ing.itemId());
                            Item item = net.minecraft.registry.Registries.ITEM.get(id);
                            if (item != null && item != Items.AIR) {
                                ingredients.put(item, ing.count());
                            }
                        } catch (Exception ignored) {}
                    }
                    if (!ingredients.isEmpty()) {
                        Recipe recipe = new Recipe(normalized, ingredients);
                        return new ResolveResult(normalized, true, recipe,
                                "recipe:resolve:found_graph=" + normalized);
                    }
                }
            }

            // Fallback: hardcoded RECIPES map
            Recipe recipe = RECIPES.get(normalized);
            if (recipe != null) {
                return new ResolveResult(normalized, true, recipe,
                        "recipe:resolve:found=" + normalized);
            }
            return new ResolveResult(normalized, false, null,
                    "recipe:resolve:not_found=" + normalized);
        } catch (Exception e) {
            return new ResolveResult(itemName, false, null, "recipe:resolve:error");
        }
    }

    public boolean hasIngredients(Map<Item, Integer> inventory, String itemName) {
        if (inventory == null || itemName == null) {
            return false;
        }
        try {
            ResolveResult result = findRecipe(itemName);
            if (!result.found() || result.recipe() == null) {
                return false;
            }
            for (Map.Entry<Item, Integer> ing : result.recipe().ingredients().entrySet()) {
                if (inventory.getOrDefault(ing.getKey(), 0) < ing.getValue()) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public AlternativeResult suggestAlternatives(String itemName) {
        if (itemName == null || itemName.isBlank()) {
            return new AlternativeResult("", List.of(), "recipe:alt:invalid");
        }
        try {
            String normalized = itemName.trim().toLowerCase(Locale.ROOT);
            List<String> alternatives = new ArrayList<>();
            String baseType = extractToolType(normalized);
            if (!baseType.isEmpty()) {
                for (String key : RECIPES.keySet()) {
                    if (key.endsWith(baseType) && !key.equals(normalized)) {
                        alternatives.add(key);
                    }
                }
            }
            return new AlternativeResult(normalized, List.copyOf(alternatives),
                    "recipe:alt:item=" + normalized + ":count=" + alternatives.size());
        } catch (Exception e) {
            return new AlternativeResult(itemName, List.of(), "recipe:alt:error");
        }
    }

    public ChainResult resolveChain(String itemName) {
        if (itemName == null || itemName.isBlank()) {
            return new ChainResult(List.of(), Map.of(), "recipe:chain:invalid");
        }
        try {
            String normalized = itemName.trim().toLowerCase(Locale.ROOT);
            List<Recipe> chain = new ArrayList<>();
            Map<String, Integer> totalRaw = new LinkedHashMap<>();
            buildChain(normalized, 1, chain, totalRaw, 0);
            return new ChainResult(List.copyOf(chain), Map.copyOf(totalRaw),
                    "recipe:chain:item=" + normalized + ":steps=" + chain.size());
        } catch (Exception e) {
            return new ChainResult(List.of(), Map.of(), "recipe:chain:error");
        }
    }

    private void buildChain(String item, int count, List<Recipe> chain,
                            Map<String, Integer> totalRaw, int depth) {
        if (depth > 10) {
            return;
        }
        Recipe recipe = RECIPES.get(item);
        if (recipe == null) {
            totalRaw.merge(item, count, Integer::sum);
            return;
        }
        chain.add(recipe);
        for (Map.Entry<Item, Integer> ing : recipe.ingredients().entrySet()) {
            String ingName = itemName(ing.getKey());
            int needed = ing.getValue() * count;
            buildChain(ingName, needed, chain, totalRaw, depth + 1);
        }
    }

    private static String extractToolType(String name) {
        if (name.contains("pickaxe")) return "pickaxe";
        if (name.contains("_axe")) return "_axe";
        if (name.contains("sword")) return "sword";
        if (name.contains("shovel")) return "shovel";
        if (name.contains("hoe")) return "hoe";
        if (name.contains("helmet")) return "helmet";
        if (name.contains("chestplate")) return "chestplate";
        if (name.contains("leggings")) return "leggings";
        if (name.contains("boots")) return "boots";
        return "";
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
