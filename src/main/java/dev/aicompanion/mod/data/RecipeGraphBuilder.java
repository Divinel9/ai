package dev.aicompanion.mod.data;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.item.Item;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.ServerRecipeManager;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Auto-built recipe dependency graph from the server's RecipeManager.
 * <p>
 * Built once at startup when the server's recipes are available. Provides:
 * <ul>
 *   <li>{@link #findRecipe(String)} — find how to craft an item</li>
 *   <li>{@link #craftableWith(Set)} — what can be crafted with given materials</li>
 *   <li>{@link #dependencyChain(String)} — full recursive dependency chain</li>
 * </ul>
 */
public final class RecipeGraphBuilder {

    /** A single recipe node in the graph. */
    public record RecipeNode(
        String outputId,
        int outputCount,
        List<RecipeIngredient> ingredients,
        boolean needsCraftingTable
    ) {}

    /** A single ingredient requirement. */
    public record RecipeIngredient(String itemId, int count) {}

    private final Map<String, RecipeNode> graph = new HashMap<>();

    // Singleton instance — built once, shared across all companions
    private static volatile RecipeGraphBuilder instance;

    private RecipeGraphBuilder() {}

    /**
     * Get the singleton instance. Returns null if not yet built.
     */
    public static RecipeGraphBuilder getInstance() {
        return instance;
    }

    /**
     * Build the recipe graph from the server's RecipeManager.
     * Must be called from the server thread when recipes are loaded.
     */
    public static RecipeGraphBuilder build(ServerRecipeManager manager) {
        RecipeGraphBuilder builder = new RecipeGraphBuilder();
        int count = 0;

        try {
            // Iterate all recipes, filter for crafting recipes
            Collection<RecipeEntry<?>> allRecipes = manager.values();

            for (RecipeEntry<?> entry : allRecipes) {
                if (!(entry.value() instanceof CraftingRecipe)) continue;
                CraftingRecipe recipe = (CraftingRecipe) entry.value();

                try {
                    RecipeNode node = extractNode(recipe);
                    if (node != null && !node.outputId().isEmpty()) {
                        // If multiple recipes produce the same item, keep the one with fewer ingredients
                        RecipeNode existing = builder.graph.get(node.outputId());
                        if (existing == null || node.ingredients().size() < existing.ingredients().size()) {
                            builder.graph.put(node.outputId(), node);
                            count++;
                        }
                    }
                } catch (Exception e) {
                    // Skip individual recipe errors silently
                    AiCompanionMod.LOGGER.trace("[RecipeGraph] Failed to extract recipe: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[RecipeGraph] Failed to iterate recipes: {}", e.getMessage());
        }

        AiCompanionMod.LOGGER.info("[RecipeGraph] Built recipe graph with {} crafting recipes", count);
        instance = builder;
        return builder;
    }

    /**
     * Find the recipe for a given output item ID (e.g. "wooden_pickaxe").
     */
    public Optional<RecipeNode> findRecipe(String outputItemId) {
        if (outputItemId == null || outputItemId.isBlank()) return Optional.empty();
        String normalized = outputItemId.toLowerCase(java.util.Locale.ROOT).trim();
        if (normalized.startsWith("minecraft:")) {
            normalized = normalized.substring("minecraft:".length());
        }
        return Optional.ofNullable(graph.get(normalized));
    }

    /**
     * Find all items that can be crafted with the given set of available material IDs.
     */
    public List<RecipeNode> craftableWith(Set<String> availableItems) {
        if (availableItems == null || availableItems.isEmpty()) return List.of();
        List<RecipeNode> result = new ArrayList<>();
        for (RecipeNode node : graph.values()) {
            boolean canCraft = true;
            for (RecipeIngredient ing : node.ingredients()) {
                if (!availableItems.contains(ing.itemId())) {
                    canCraft = false;
                    break;
                }
            }
            if (canCraft) {
                result.add(node);
            }
        }
        return result;
    }

    /**
     * Find all items that can be crafted with the given item counts (checks both presence AND quantity).
     * Use this when you need accurate craftability (e.g., before committing to a craft action).
     */
    public List<RecipeNode> craftableWithCounts(Map<String, Integer> availableCounts) {
        if (availableCounts == null || availableCounts.isEmpty()) return List.of();
        List<RecipeNode> result = new ArrayList<>();
        for (RecipeNode node : graph.values()) {
            boolean canCraft = true;
            for (RecipeIngredient ing : node.ingredients()) {
                int have = availableCounts.getOrDefault(ing.itemId(), 0);
                if (have < ing.count()) {
                    canCraft = false;
                    break;
                }
            }
            if (canCraft) {
                result.add(node);
            }
        }
        return result;
    }

    /**
     * Build a full dependency chain for crafting a target item.
     * E.g. wooden_pickaxe -> [oak_planks (from oak_log), stick (from oak_planks), wooden_pickaxe]
     * Returns recipes in bottom-up order (raw materials first).
     */
    public List<RecipeNode> dependencyChain(String targetItemId) {
        if (targetItemId == null || targetItemId.isBlank()) return List.of();
        String normalized = targetItemId.toLowerCase(java.util.Locale.ROOT).trim();
        if (normalized.startsWith("minecraft:")) {
            normalized = normalized.substring("minecraft:".length());
        }
        List<RecipeNode> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        buildChainRecursive(normalized, chain, visited, 0);
        return chain;
    }

    /**
     * Check if the graph has been built (non-empty).
     */
    public boolean isReady() {
        return !graph.isEmpty();
    }

    /**
     * Get the total number of recipes in the graph.
     */
    public int size() {
        return graph.size();
    }

    // ── Internal ─────────────────────────────────────────────────────────────

    private void buildChainRecursive(String itemId, List<RecipeNode> chain, Set<String> visited, int depth) {
        if (depth > 10 || visited.contains(itemId)) return;
        visited.add(itemId);

        RecipeNode node = graph.get(itemId);
        if (node == null) return;

        // Recurse into ingredients first (depth-first, bottom-up)
        for (RecipeIngredient ing : node.ingredients()) {
            buildChainRecursive(ing.itemId(), chain, visited, depth + 1);
        }
        chain.add(node);
    }

    private static RecipeNode extractNode(CraftingRecipe recipe) {
        if (recipe instanceof ShapedRecipe shaped) {
            return extractFromShaped(shaped);
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            return extractFromShapeless(shapeless);
        }
        // SpecialCraftingRecipe (banner, firework, etc.) — skip, not useful for companion AI
        return null;
    }

    // Cached reflection fields (resolved once)
    private static volatile Field shapedResultField;
    private static volatile Field shapelessResultField;
    private static volatile Field shapelessIngredientsField;
    private static volatile boolean reflectionResolved;

    private static synchronized void resolveReflection() {
        if (reflectionResolved) return;
        reflectionResolved = true;
        // Minecraft 1.21.4에서 필드 이름이 바뀔 수 있으므로 여러 이름 시도
        shapedResultField = tryResolveField(ShapedRecipe.class, "result", "output", "resultStack", "field_17345");
        shapelessResultField = tryResolveField(ShapelessRecipe.class, "result", "output", "resultStack", "field_17347");
        shapelessIngredientsField = tryResolveListField(ShapelessRecipe.class, "ingredients", "input", "ingredientList", "field_17348");
        if (shapedResultField == null) AiCompanionMod.LOGGER.warn("[RecipeGraph] ShapedRecipe result field not found");
        if (shapelessResultField == null) AiCompanionMod.LOGGER.warn("[RecipeGraph] ShapelessRecipe result field not found");
        if (shapelessIngredientsField == null) AiCompanionMod.LOGGER.warn("[RecipeGraph] ShapelessRecipe ingredients field not found");
    }

    /**
     * Resolve a List-typed field by name, with fallback to first List field.
     * Used for ingredient lists to avoid accidentally matching an ItemStack field.
     */
    private static Field tryResolveListField(Class<?> clazz, String... names) {
        for (String name : names) {
            try {
                Field f = clazz.getDeclaredField(name);
                f.setAccessible(true);
                AiCompanionMod.LOGGER.info("[RecipeGraph] Resolved {}.{}", clazz.getSimpleName(), name);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        // Fallback: find first List-typed field
        for (Field f : clazz.getDeclaredFields()) {
            if (f.getType() == java.util.List.class) {
                f.setAccessible(true);
                AiCompanionMod.LOGGER.info("[RecipeGraph] Resolved {}.{} (by List type match)", clazz.getSimpleName(), f.getName());
                return f;
            }
        }
        return null;
    }

    private static Field tryResolveField(Class<?> clazz, String... names) {
        for (String name : names) {
            try {
                Field f = clazz.getDeclaredField(name);
                f.setAccessible(true);
                AiCompanionMod.LOGGER.info("[RecipeGraph] Resolved {}.{}", clazz.getSimpleName(), name);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        // 모든 이름 실패 시 모든 필드를 순회해서 ItemStack 타입 찾기
        for (Field f : clazz.getDeclaredFields()) {
            if (f.getType() == net.minecraft.item.ItemStack.class) {
                f.setAccessible(true);
                AiCompanionMod.LOGGER.info("[RecipeGraph] Resolved {}.{} (by type match)", clazz.getSimpleName(), f.getName());
                return f;
            }
        }
        return null;
    }

    private static ItemStack getResult(ShapedRecipe shaped) {
        resolveReflection();
        if (shapedResultField != null) {
            try {
                return (ItemStack) shapedResultField.get(shaped);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[RecipeGraph] Failed to read ShapedRecipe result via reflection: {}", e.getMessage());
            }
        }
        AiCompanionMod.LOGGER.debug("[RecipeGraph] Returning EMPTY for ShapedRecipe — shapedResultField={}", shapedResultField != null ? "resolved" : "null");
        return ItemStack.EMPTY;
    }

    private static ItemStack getResult(ShapelessRecipe shapeless) {
        resolveReflection();
        if (shapelessResultField != null) {
            try {
                return (ItemStack) shapelessResultField.get(shapeless);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[RecipeGraph] Failed to read ShapelessRecipe result via reflection: {}", e.getMessage());
            }
        }
        AiCompanionMod.LOGGER.debug("[RecipeGraph] Returning EMPTY for ShapelessRecipe — shapelessResultField={}", shapelessResultField != null ? "resolved" : "null");
        return ItemStack.EMPTY;
    }

    @SuppressWarnings("unchecked")
    private static List<Ingredient> getShapelessIngredients(ShapelessRecipe shapeless) {
        resolveReflection();
        if (shapelessIngredientsField != null) {
            try {
                Object raw = shapelessIngredientsField.get(shapeless);
                if (raw instanceof List<?> rawList) {
                    List<Ingredient> result = new ArrayList<>();
                    for (Object element : rawList) {
                        if (element instanceof Ingredient ing) {
                            result.add(ing);
                        } else if (element instanceof Optional<?> opt) {
                            // Handle List<Optional<Ingredient>> — unwrap non-empty optionals
                            if (opt.isPresent() && opt.get() instanceof Ingredient ing) {
                                result.add(ing);
                            }
                        }
                    }
                    return result;
                }
            } catch (Exception e) { /* fall through */ }
        }
        // Fallback: use getIngredientPlacement
        return shapeless.getIngredientPlacement().getIngredients();
    }

    private static RecipeNode extractFromShaped(ShapedRecipe shaped) {
        ItemStack result = getResult(shaped);
        if (result.isEmpty()) return null;

        String outputId = Registries.ITEM.getId(result.getItem()).getPath();
        int outputCount = result.getCount();

        // Determine if needs crafting table (grid > 2x2)
        boolean needsTable = shaped.getWidth() > 2 || shaped.getHeight() > 2;

        // Extract ingredients: merge duplicates, count occurrences
        Map<String, Integer> ingredientCounts = new LinkedHashMap<>();
        List<Optional<Ingredient>> ingredients = shaped.getIngredients();

        for (Optional<Ingredient> optIng : ingredients) {
            if (optIng.isEmpty()) continue;
            Ingredient ing = optIng.get();
            if (ing.isEmpty()) continue;
            String itemId = firstItemId(ing);
            if (itemId != null) {
                ingredientCounts.merge(itemId, 1, Integer::sum);
            }
        }

        // Also check ingredient count to determine if > 4 slots used (needs table)
        int totalSlots = 0;
        for (Optional<Ingredient> optIng : ingredients) {
            if (optIng.isPresent() && !optIng.get().isEmpty()) totalSlots++;
        }
        if (totalSlots > 4) needsTable = true;

        List<RecipeIngredient> recipeIngredients = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : ingredientCounts.entrySet()) {
            recipeIngredients.add(new RecipeIngredient(entry.getKey(), entry.getValue()));
        }

        if (recipeIngredients.isEmpty()) return null;
        return new RecipeNode(outputId, outputCount, recipeIngredients, needsTable);
    }

    private static RecipeNode extractFromShapeless(ShapelessRecipe shapeless) {
        ItemStack result = getResult(shapeless);
        if (result.isEmpty()) return null;

        String outputId = Registries.ITEM.getId(result.getItem()).getPath();
        int outputCount = result.getCount();

        Map<String, Integer> ingredientCounts = new LinkedHashMap<>();
        List<Ingredient> ings = getShapelessIngredients(shapeless);
        for (Ingredient ing : ings) {
            if (ing.isEmpty()) continue;
            String itemId = firstItemId(ing);
            if (itemId != null) {
                ingredientCounts.merge(itemId, 1, Integer::sum);
            }
        }

        boolean needsTable = ings.size() > 4;

        List<RecipeIngredient> recipeIngredients = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : ingredientCounts.entrySet()) {
            recipeIngredients.add(new RecipeIngredient(entry.getKey(), entry.getValue()));
        }

        if (recipeIngredients.isEmpty()) return null;
        return new RecipeNode(outputId, outputCount, recipeIngredients, needsTable);
    }

    /**
     * Get the first matching item ID from an Ingredient.
     * Uses the Ingredient.getMatchingItems() stream API.
     */
    private static String firstItemId(Ingredient ingredient) {
        try {
            Optional<RegistryEntry<Item>> first = ingredient.getMatchingItems().findFirst();
            if (first.isPresent()) {
                Item item = first.get().value();
                return Registries.ITEM.getId(item).getPath();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[RecipeGraph] Failed to resolve ingredient item ID: {}", e.getMessage());
        }
        return null;
    }
}
