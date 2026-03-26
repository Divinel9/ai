package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Crafts items using RecipeManager (real game recipes) with KnowledgeCraftingDB fallback.
 * Checks for crafting table proximity for 3x3 recipes.
 * Consumes materials from companion inventory and produces output.
 */
public final class CraftSkill implements Skill {
    private static final int CRAFTING_TABLE_RANGE = 4;

    // Korean alias -> item ID mapping
    private static final Map<String, String> ALIASES = Map.ofEntries(
        Map.entry("나무곡괭이", "wooden_pickaxe"),
        Map.entry("돌곡괭이", "stone_pickaxe"),
        Map.entry("철곡괭이", "iron_pickaxe"),
        Map.entry("다이아곡괭이", "diamond_pickaxe"),
        Map.entry("다이아몬드곡괭이", "diamond_pickaxe"),
        Map.entry("작업대", "crafting_table"),
        Map.entry("화로", "furnace"),
        Map.entry("상자", "chest"),
        Map.entry("철검", "iron_sword"),
        Map.entry("다이아검", "diamond_sword"),
        Map.entry("다이아몬드검", "diamond_sword"),
        Map.entry("방패", "shield"),
        Map.entry("활", "bow"),
        Map.entry("화살", "arrow"),
        Map.entry("횃불", "torch"),
        Map.entry("침대", "bed"),
        Map.entry("양동이", "bucket"),
        Map.entry("막대기", "stick"),
        Map.entry("판자", "oak_planks"),
        Map.entry("나무판자", "oak_planks"),
        Map.entry("철갑옷", "iron_chestplate"),
        Map.entry("다이아갑옷", "diamond_chestplate"),
        // Short aliases for common materials
        Map.entry("wood", "oak_planks"),
        Map.entry("wooden", "oak_planks"),
        Map.entry("나무", "oak_planks"),
        Map.entry("plank", "oak_planks"),
        Map.entry("planks", "oak_planks"),
        Map.entry("log", "oak_log"),
        Map.entry("나무원목", "oak_log"),
        Map.entry("원목", "oak_log"),
        Map.entry("돌", "cobblestone"),
        Map.entry("stone", "cobblestone"),
        Map.entry("철", "iron_ingot"),
        Map.entry("다이아", "diamond"),
        Map.entry("다이아몬드", "diamond")
    );

    // Fallback recipes: item_id -> list of "material xCount"
    private static final Map<String, List<String>> FALLBACK_RECIPES = Map.ofEntries(
        Map.entry("wooden_pickaxe", List.of("oak_planks x3", "stick x2")),
        Map.entry("stone_pickaxe", List.of("cobblestone x3", "stick x2")),
        Map.entry("iron_pickaxe", List.of("iron_ingot x3", "stick x2")),
        Map.entry("diamond_pickaxe", List.of("diamond x3", "stick x2")),
        Map.entry("crafting_table", List.of("oak_planks x4")),
        Map.entry("furnace", List.of("cobblestone x8")),
        Map.entry("chest", List.of("oak_planks x8")),
        Map.entry("iron_sword", List.of("iron_ingot x2", "stick x1")),
        Map.entry("diamond_sword", List.of("diamond x2", "stick x1")),
        Map.entry("shield", List.of("iron_ingot x1", "oak_planks x6")),
        Map.entry("bow", List.of("stick x3", "string x3")),
        Map.entry("arrow", List.of("flint x1", "stick x1", "feather x1")),
        Map.entry("torch", List.of("coal x1", "stick x1")),
        Map.entry("bed", List.of("wool x3", "oak_planks x3")),
        Map.entry("bucket", List.of("iron_ingot x3")),
        Map.entry("stick", List.of("oak_planks x2")),
        Map.entry("oak_planks", List.of("oak_log x1")),
        Map.entry("anvil", List.of("iron_block x3", "iron_ingot x4")),
        Map.entry("brewing_stand", List.of("blaze_rod x1", "cobblestone x3"))
    );

    // Items that only need 2x2 grid (can craft in inventory)
    private static final List<String> INVENTORY_CRAFTABLE = List.of(
        "crafting_table", "torch", "stick", "oak_planks", "birch_planks",
        "spruce_planks", "jungle_planks", "acacia_planks", "dark_oak_planks",
        "cherry_planks", "mangrove_planks"
    );

    private final String itemId;
    private final String resolvedId;
    private final int count;
    private int craftedCount;
    private boolean attempted;

    public CraftSkill(String itemId, int count) {
        this.itemId = itemId;
        this.resolvedId = resolveItemId(itemId);
        this.count = count;
    }

    @Override
    public String name() { return "craft"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("craft")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.NO_RECIPE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: if constructor had no item, try reading from ctx
        if ((this.resolvedId == null || this.resolvedId.isBlank()) && ctx != null) {
            String ctxItem = ctx.itemId();
            if (ctxItem == null || ctxItem.isBlank()) {
                ctxItem = ctx.args().has("item") ? ctx.args().get("item").getAsString() : null;
            }
            if (ctxItem != null && !ctxItem.isBlank()) {
                return new CraftSkill(ctxItem, ctx.itemCount() > 0 ? ctx.itemCount() : this.count).tick(companion);
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        if (this.craftedCount >= this.count) {
            return SkillResult.success("crafted " + this.craftedCount + " " + this.resolvedId);
        }

        // Resolve target item
        Identifier targetId = Identifier.of("minecraft", this.resolvedId);
        if (!Registries.ITEM.containsId(targetId)) {
            return SkillResult.failed("unknown_item: " + this.resolvedId);
        }
        Item targetItem = Registries.ITEM.get(targetId);

        // Check crafting table proximity for 3x3 recipes
        boolean needsTable = !INVENTORY_CRAFTABLE.contains(this.resolvedId);
        if (needsTable && !hasCraftingTableNearby(companion)) {
            return SkillResult.failed("crafting_table_required: need a crafting table within " + CRAFTING_TABLE_RANGE + " blocks");
        }

        AiCompanionMod.LOGGER.info("[CRAFT] resolvedId='{}' targetItem='{}' attempted={}", this.resolvedId, Registries.ITEM.getId(targetItem).getPath(), this.attempted);

        // Use FALLBACK_RECIPES first (reliable), then RecipeManager as last resort
        List<String> fallbackIngredients = FALLBACK_RECIPES.get(this.resolvedId);
        if (fallbackIngredients != null) {
            AiCompanionMod.LOGGER.info("[CRAFT] Using fallback recipe for '{}': {}", this.resolvedId, fallbackIngredients);
            return executeCraftWithFallback(companion, targetItem, fallbackIngredients);
        }

        // Try RecipeManager reflection (less reliable, can return wrong recipe)
        RecipeManager recipeManager = serverWorld.getServer().getRecipeManager();
        Optional<RecipeMatch> recipeMatch = findRecipe(recipeManager, companion, targetItem);

        if (recipeMatch.isPresent()) {
            // Double-check the output matches what we want
            if (recipeMatch.get().output().getItem() == targetItem) {
                return executeCraftWithRecipeMatch(companion, targetItem, recipeMatch.get());
            }
        }

        return SkillResult.failed("no_recipe_found: " + this.resolvedId);
    }

    private SkillResult executeCraftWithRecipeMatch(CompanionEntity companion, Item targetItem, RecipeMatch recipe) {
        int remainingToCraft = this.count - this.craftedCount;
        int craftOperations = (int) Math.ceil((double) remainingToCraft / Math.max(1, recipe.output.getCount()));

        Map<Item, Integer> requiredItems = resolveRequiredItems(recipe.ingredients, craftOperations);
        if (requiredItems.isEmpty()) {
            return SkillResult.failed("material_resolve_failed: " + this.resolvedId);
        }

        InventoryController inv = companion.getInventoryController();

        // Check materials availability
        List<String> missing = new ArrayList<>();
        for (Map.Entry<Item, Integer> entry : requiredItems.entrySet()) {
            int available = inv.getCount(entry.getKey());
            if (available < entry.getValue()) {
                String itemName = Registries.ITEM.getId(entry.getKey()).getPath();
                missing.add(itemName + " x" + (entry.getValue() - available));
            }
        }
        if (!missing.isEmpty()) {
            return SkillResult.failed("missing_materials: " + String.join(", ", missing));
        }

        // Consume materials
        for (Map.Entry<Item, Integer> entry : requiredItems.entrySet()) {
            inv.consume(entry.getKey(), entry.getValue());
        }

        // Create output
        int producedCount = recipe.output.getCount() * craftOperations;
        inv.add(new ItemStack(targetItem, producedCount));
        companion.swingHand(Hand.MAIN_HAND);
        this.craftedCount += producedCount;

        if (this.craftedCount >= this.count) {
            return SkillResult.success("crafted " + this.craftedCount + " " + this.resolvedId);
        }
        return SkillResult.running("crafting " + this.resolvedId + " " + this.craftedCount + "/" + this.count);
    }

    private SkillResult executeCraftWithFallback(CompanionEntity companion, Item targetItem, List<String> ingredients) {
        InventoryController inv = companion.getInventoryController();

        // Parse fallback ingredients: "item_id xCount"
        Map<Item, Integer> required = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();

        for (String ing : ingredients) {
            String[] parts = ing.split("\\s+x");
            if (parts.length != 2) continue;
            String matId = parts[0].trim();
            int matCount;
            try {
                matCount = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException e) {
                continue;
            }

            Identifier matIdentifier = Identifier.of("minecraft", matId);
            if (!Registries.ITEM.containsId(matIdentifier)) continue;
            Item matItem = Registries.ITEM.get(matIdentifier);
            required.merge(matItem, matCount, Integer::sum);
        }

        if (required.isEmpty()) {
            return SkillResult.failed("fallback_recipe_parse_failed: " + this.resolvedId);
        }

        // Check availability — auto-craft sub-materials if possible
        for (Map.Entry<Item, Integer> entry : required.entrySet()) {
            int available = inv.getCount(entry.getKey());
            AiCompanionMod.LOGGER.info("[CRAFT] Material check: {} need={} have={}", Registries.ITEM.getId(entry.getKey()).getPath(), entry.getValue(), available);
            if (available < entry.getValue()) {
                int deficit = entry.getValue() - available;
                String subItemId = Registries.ITEM.getId(entry.getKey()).getPath();
                // Try to auto-craft the missing sub-material
                if (FALLBACK_RECIPES.containsKey(subItemId)) {
                    int crafted = autoCraftSubMaterial(companion, inv, subItemId, deficit);
                    available += crafted;
                }
                if (available < entry.getValue()) {
                    String itemName = Registries.ITEM.getId(entry.getKey()).getPath();
                    missing.add(itemName + " x" + (entry.getValue() - available));
                }
            }
        }
        if (!missing.isEmpty()) {
            return SkillResult.failed("missing_materials: " + String.join(", ", missing));
        }

        // Consume materials
        for (Map.Entry<Item, Integer> entry : required.entrySet()) {
            inv.consume(entry.getKey(), entry.getValue());
        }

        // Create output
        inv.add(new ItemStack(targetItem, 1));
        companion.swingHand(Hand.MAIN_HAND);
        this.craftedCount++;
        AiCompanionMod.LOGGER.info("[CRAFT] Successfully crafted {} (resolvedId={}, targetItem={})", this.craftedCount, this.resolvedId, Registries.ITEM.getId(targetItem).getPath());

        if (this.craftedCount >= this.count) {
            return SkillResult.success("crafted " + this.craftedCount + " " + this.resolvedId);
        }
        return SkillResult.running("crafting " + this.resolvedId + " " + this.craftedCount + "/" + this.count);
    }

    /**
     * Auto-craft a sub-material using FALLBACK_RECIPES (1 level deep).
     * e.g. need oak_planks but have oak_log → craft oak_planks from oak_log.
     * Returns the number of items successfully crafted.
     */
    private static int autoCraftSubMaterial(CompanionEntity companion, InventoryController inv, String subItemId, int needed) {
        List<String> subRecipe = FALLBACK_RECIPES.get(subItemId);
        if (subRecipe == null) return 0;

        int totalCrafted = 0;
        // Determine output count per craft (e.g. oak_log→oak_planks gives 4)
        int outputPerCraft = subItemId.endsWith("_planks") ? 4 : subItemId.equals("stick") ? 4 : 1;

        int craftAttempts = (int) Math.ceil((double) needed / outputPerCraft);
        for (int attempt = 0; attempt < craftAttempts; attempt++) {
            // Check if we have all sub-materials
            boolean canCraft = true;
            Map<Item, Integer> subRequired = new LinkedHashMap<>();
            for (String ing : subRecipe) {
                String[] parts = ing.split("\\s+x");
                if (parts.length != 2) { canCraft = false; break; }
                String matId = parts[0].trim();
                int matCount;
                try { matCount = Integer.parseInt(parts[1].trim()); } catch (NumberFormatException e) { canCraft = false; break; }
                Identifier matIdentifier = Identifier.of("minecraft", matId);
                if (!Registries.ITEM.containsId(matIdentifier)) { canCraft = false; break; }
                Item matItem = Registries.ITEM.get(matIdentifier);
                subRequired.merge(matItem, matCount, Integer::sum);
            }
            if (!canCraft) break;

            // Verify availability
            for (Map.Entry<Item, Integer> e : subRequired.entrySet()) {
                if (inv.getCount(e.getKey()) < e.getValue()) { canCraft = false; break; }
            }
            if (!canCraft) break;

            // Consume and produce
            for (Map.Entry<Item, Integer> e : subRequired.entrySet()) {
                inv.consume(e.getKey(), e.getValue());
            }
            Identifier subId = Identifier.of("minecraft", subItemId);
            if (Registries.ITEM.containsId(subId)) {
                Item subItem = Registries.ITEM.get(subId);
                inv.add(new ItemStack(subItem, outputPerCraft));
                totalCrafted += outputPerCraft;
            }
            companion.swingHand(Hand.MAIN_HAND);
        }
        return totalCrafted;
    }

    // --- Crafting table proximity check (from CraftItemTool) ---

    private static boolean hasCraftingTableNearby(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(
            center.add(-CRAFTING_TABLE_RANGE, -CRAFTING_TABLE_RANGE, -CRAFTING_TABLE_RANGE),
            center.add(CRAFTING_TABLE_RANGE, CRAFTING_TABLE_RANGE, CRAFTING_TABLE_RANGE)
        )) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.CRAFTING_TABLE)) {
                return true;
            }
        }
        return false;
    }

    // --- RecipeManager reflection-based recipe matching (from CraftItemTool) ---

    private static Optional<RecipeMatch> findRecipe(RecipeManager recipeManager, CompanionEntity companion, Item targetItem) {
        for (Object entry : getAllRecipesViaReflection(recipeManager)) {
            Object recipe = unwrapRecipe(entry);
            if (recipe == null || !isSupportedCraftRecipe(recipe)) {
                continue;
            }
            ItemStack output = extractRecipeOutput(recipe, companion, recipeManager);
            if (output.isEmpty() || output.getItem() != targetItem) {
                continue;
            }
            List<Ingredient> ingredients = extractIngredients(recipe);
            if (!ingredients.isEmpty()) {
                return Optional.of(new RecipeMatch(output, ingredients));
            }
        }
        return Optional.empty();
    }

    private static boolean isSupportedCraftRecipe(Object recipe) {
        String recipeClass = recipe.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return !recipeClass.contains("smelt")
            && !recipeClass.contains("blast")
            && !recipeClass.contains("smok")
            && !recipeClass.contains("campfire");
    }

    @SuppressWarnings("unchecked")
    private static Collection<Object> getAllRecipesViaReflection(RecipeManager recipeManager) {
        try {
            Method m = recipeManager.getClass().getMethod("values");
            Object result = m.invoke(recipeManager);
            if (result instanceof Collection<?> c) {
                return (Collection<Object>) c;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for recipe values() failed", e);
        }
        return List.of();
    }

    private static Object unwrapRecipe(Object recipeEntry) {
        if (recipeEntry == null) return null;
        try {
            Method value = recipeEntry.getClass().getMethod("value");
            return value.invoke(recipeEntry);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for recipe value() failed", e);
            return recipeEntry;
        }
    }

    private static ItemStack extractRecipeOutput(Object recipe, CompanionEntity companion, RecipeManager recipeManager) {
        for (Method method : recipe.getClass().getMethods()) {
            if (!method.getName().equals("getResult") || !ItemStack.class.isAssignableFrom(method.getReturnType())) {
                continue;
            }
            try {
                if (method.getParameterCount() == 0) {
                    return (ItemStack) method.invoke(recipe);
                }
                if (method.getParameterCount() == 1) {
                    Object argument = resolveRecipeArgument(method.getParameterTypes()[0], companion, recipeManager);
                    if (argument != null) {
                        return (ItemStack) method.invoke(recipe, argument);
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for getResult() failed: {}", method, e);
            }
        }
        return ItemStack.EMPTY;
    }

    private static Object resolveRecipeArgument(Class<?> parameterType, CompanionEntity companion, RecipeManager recipeManager) {
        if (parameterType.isInstance(recipeManager)) {
            return recipeManager;
        }
        try {
            Method worldRegistryManager = companion.getWorld().getClass().getMethod("getRegistryManager");
            Object registryManager = worldRegistryManager.invoke(companion.getWorld());
            if (parameterType.isInstance(registryManager)) {
                return registryManager;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for world getRegistryManager() failed", e);
        }
        try {
            Object server = companion.getWorld().getServer();
            if (server != null) {
                Method serverRegistryManager = server.getClass().getMethod("getRegistryManager");
                Object registryManager = serverRegistryManager.invoke(server);
                if (parameterType.isInstance(registryManager)) {
                    return registryManager;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for server getRegistryManager() failed", e);
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<Ingredient> extractIngredients(Object recipe) {
        try {
            Method method = recipe.getClass().getMethod("getIngredients");
            Object result = method.invoke(recipe);
            if (result instanceof List<?> list) {
                List<Ingredient> ingredients = new ArrayList<>();
                for (Object value : list) {
                    if (value instanceof Ingredient ingredient && !ingredient.isEmpty()) {
                        ingredients.add(ingredient);
                    }
                }
                return ingredients;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for getIngredients() failed", e);
        }
        return List.of();
    }

    private static Map<Item, Integer> resolveRequiredItems(List<Ingredient> ingredients, int craftOperations) {
        Map<Item, Integer> required = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            Optional<Item> item = firstMatchingItem(ingredient);
            if (item.isEmpty()) {
                return Map.of();
            }
            required.merge(item.get(), craftOperations, Integer::sum);
        }
        return required;
    }

    private static Optional<Item> firstMatchingItem(Ingredient ingredient) {
        for (String methodName : List.of("getMatchingStacks", "getMatchingItems")) {
            try {
                Object result = ingredient.getClass().getMethod(methodName).invoke(ingredient);
                Optional<Item> item = firstMatchingItemFromResult(result);
                if (item.isPresent()) {
                    return item;
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for {} failed", methodName, e);
            }
        }
        return Optional.empty();
    }

    private static Optional<Item> firstMatchingItemFromResult(Object result) {
        if (result == null) return Optional.empty();
        if (result instanceof ItemStack[] stacks) {
            for (ItemStack stack : stacks) {
                if (!stack.isEmpty()) return Optional.of(stack.getItem());
            }
            return Optional.empty();
        }
        if (result instanceof Stream<?> stream) {
            return stream.map(CraftSkill::itemFromUnknownCandidate)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst();
        }
        if (result instanceof Collection<?> collection) {
            for (Object value : collection) {
                Optional<Item> item = itemFromUnknownCandidate(value);
                if (item.isPresent()) return item;
            }
            return Optional.empty();
        }
        if (result.getClass().isArray()) {
            int length = Array.getLength(result);
            for (int i = 0; i < length; i++) {
                Optional<Item> item = itemFromUnknownCandidate(Array.get(result, i));
                if (item.isPresent()) return item;
            }
        }
        return itemFromUnknownCandidate(result);
    }

    private static Optional<Item> itemFromUnknownCandidate(Object candidate) {
        if (candidate instanceof ItemStack stack && !stack.isEmpty()) {
            return Optional.of(stack.getItem());
        }
        if (candidate instanceof Item item) {
            return Optional.of(item);
        }
        if (candidate == null) return Optional.empty();
        try {
            Method valueMethod = candidate.getClass().getMethod("value");
            Object value = valueMethod.invoke(candidate);
            if (value instanceof Item item) {
                return Optional.of(item);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.trace("CraftSkill: reflection probe for value() on candidate failed", e);
        }
        return Optional.empty();
    }

    // --- Alias resolution ---

    private static String resolveItemId(String input) {
        if (input == null || input.isBlank()) return input;
        String lower = input.toLowerCase(Locale.ROOT).trim();
        // Strip minecraft: prefix
        if (lower.startsWith("minecraft:")) {
            lower = lower.substring("minecraft:".length());
        }
        // 1. Exact alias match first
        String alias = ALIASES.get(lower);
        if (alias != null) return alias;
        // 2. If input looks like a valid Minecraft item ID (contains underscore),
        //    assume it's already resolved and return as-is to avoid partial-match corruption.
        //    e.g. "wooden_pickaxe" should NOT partial-match "나무" → "oak_planks"
        if (lower.contains("_")) return lower;
        // 3. Partial match as last resort (only for short Korean/English fragments)
        for (Map.Entry<String, String> entry : ALIASES.entrySet()) {
            if (lower.contains(entry.getKey()) || entry.getKey().contains(lower)) {
                return entry.getValue();
            }
        }
        return lower;
    }

    private record RecipeMatch(ItemStack output, List<Ingredient> ingredients) {}
}
