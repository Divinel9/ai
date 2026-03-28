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
        // Tool aliases (Korean)
        Map.entry("나무검", "wooden_sword"),
        Map.entry("나무도끼", "wooden_axe"),
        Map.entry("나무삽", "wooden_shovel"),
        Map.entry("나무괭이", "wooden_hoe"),
        Map.entry("돌검", "stone_sword"),
        Map.entry("돌도끼", "stone_axe"),
        Map.entry("돌삽", "stone_shovel"),
        Map.entry("돌괭이", "stone_hoe"),
        Map.entry("철도끼", "iron_axe"),
        Map.entry("철삽", "iron_shovel"),
        Map.entry("철괭이", "iron_hoe"),
        Map.entry("다이아도끼", "diamond_axe"),
        Map.entry("다이아삽", "diamond_shovel"),
        Map.entry("다이아괭이", "diamond_hoe"),
        // Armor aliases (Korean)
        Map.entry("철투구", "iron_helmet"),
        Map.entry("철바지", "iron_leggings"),
        Map.entry("철부츠", "iron_boots"),
        Map.entry("다이아투구", "diamond_helmet"),
        Map.entry("다이아바지", "diamond_leggings"),
        Map.entry("다이아부츠", "diamond_boots"),
        // Building block aliases (Korean)
        Map.entry("문", "oak_door"),
        Map.entry("울타리", "oak_fence"),
        Map.entry("사다리", "ladder"),
        Map.entry("표지판", "oak_sign"),
        Map.entry("보트", "oak_boat"),
        Map.entry("배", "oak_boat"),
        Map.entry("유리판", "glass_pane"),
        Map.entry("철창", "iron_bars"),
        Map.entry("모루", "anvil"),
        Map.entry("랜턴", "lantern"),
        Map.entry("캠프파이어", "campfire"),
        Map.entry("낚싯대", "fishing_rod"),
        Map.entry("가위", "shears"),
        Map.entry("호퍼", "hopper"),
        Map.entry("레일", "rail"),
        Map.entry("마인카트", "minecart"),
        Map.entry("피스톤", "piston"),
        Map.entry("다이너마이트", "tnt"),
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

    // TODO: Replace FALLBACK_RECIPES with RecipeManager-based lookup. This massive hardcoded map
    // duplicates data already available via world.getRecipeManager(). Keep as last-resort fallback only.
    // Fallback recipes: item_id -> list of "material xCount"
    private static final Map<String, List<String>> FALLBACK_RECIPES = buildFallbackRecipes();

    private static Map<String, List<String>> buildFallbackRecipes() {
        Map<String, List<String>> r = new LinkedHashMap<>();

        // === Basic materials ===
        r.put("stick", List.of("oak_planks x2"));
        r.put("oak_planks", List.of("oak_log x1"));
        r.put("birch_planks", List.of("birch_log x1"));
        r.put("spruce_planks", List.of("spruce_log x1"));
        r.put("jungle_planks", List.of("jungle_log x1"));
        r.put("acacia_planks", List.of("acacia_log x1"));
        r.put("dark_oak_planks", List.of("dark_oak_log x1"));
        r.put("cherry_planks", List.of("cherry_log x1"));
        r.put("mangrove_planks", List.of("mangrove_log x1"));
        r.put("iron_block", List.of("iron_ingot x9"));
        r.put("gold_block", List.of("gold_ingot x9"));
        r.put("diamond_block", List.of("diamond x9"));
        r.put("iron_nugget", List.of("iron_ingot x1")); // gives 9 but counted as 1
        r.put("gold_nugget", List.of("gold_ingot x1")); // gives 9

        // === Wooden tools ===
        r.put("wooden_pickaxe", List.of("oak_planks x3", "stick x2"));
        r.put("wooden_axe", List.of("oak_planks x3", "stick x2"));
        r.put("wooden_sword", List.of("oak_planks x2", "stick x1"));
        r.put("wooden_shovel", List.of("oak_planks x1", "stick x2"));
        r.put("wooden_hoe", List.of("oak_planks x2", "stick x2"));

        // === Stone tools ===
        r.put("stone_pickaxe", List.of("cobblestone x3", "stick x2"));
        r.put("stone_axe", List.of("cobblestone x3", "stick x2"));
        r.put("stone_sword", List.of("cobblestone x2", "stick x1"));
        r.put("stone_shovel", List.of("cobblestone x1", "stick x2"));
        r.put("stone_hoe", List.of("cobblestone x2", "stick x2"));

        // === Iron tools ===
        r.put("iron_pickaxe", List.of("iron_ingot x3", "stick x2"));
        r.put("iron_axe", List.of("iron_ingot x3", "stick x2"));
        r.put("iron_sword", List.of("iron_ingot x2", "stick x1"));
        r.put("iron_shovel", List.of("iron_ingot x1", "stick x2"));
        r.put("iron_hoe", List.of("iron_ingot x2", "stick x2"));

        // === Diamond tools ===
        r.put("diamond_pickaxe", List.of("diamond x3", "stick x2"));
        r.put("diamond_axe", List.of("diamond x3", "stick x2"));
        r.put("diamond_sword", List.of("diamond x2", "stick x1"));
        r.put("diamond_shovel", List.of("diamond x1", "stick x2"));
        r.put("diamond_hoe", List.of("diamond x2", "stick x2"));

        // === Gold tools ===
        r.put("golden_pickaxe", List.of("gold_ingot x3", "stick x2"));
        r.put("golden_axe", List.of("gold_ingot x3", "stick x2"));
        r.put("golden_sword", List.of("gold_ingot x2", "stick x1"));
        r.put("golden_shovel", List.of("gold_ingot x1", "stick x2"));
        r.put("golden_hoe", List.of("gold_ingot x2", "stick x2"));

        // === Iron armor ===
        r.put("iron_helmet", List.of("iron_ingot x5"));
        r.put("iron_chestplate", List.of("iron_ingot x8"));
        r.put("iron_leggings", List.of("iron_ingot x7"));
        r.put("iron_boots", List.of("iron_ingot x4"));

        // === Diamond armor ===
        r.put("diamond_helmet", List.of("diamond x5"));
        r.put("diamond_chestplate", List.of("diamond x8"));
        r.put("diamond_leggings", List.of("diamond x7"));
        r.put("diamond_boots", List.of("diamond x4"));

        // === Gold armor ===
        r.put("golden_helmet", List.of("gold_ingot x5"));
        r.put("golden_chestplate", List.of("gold_ingot x8"));
        r.put("golden_leggings", List.of("gold_ingot x7"));
        r.put("golden_boots", List.of("gold_ingot x4"));

        // === Stations ===
        r.put("crafting_table", List.of("oak_planks x4"));
        r.put("furnace", List.of("cobblestone x8"));
        r.put("chest", List.of("oak_planks x8"));
        r.put("anvil", List.of("iron_block x3", "iron_ingot x4"));
        r.put("brewing_stand", List.of("blaze_rod x1", "cobblestone x3"));
        r.put("enchanting_table", List.of("diamond x2", "obsidian x4", "book x1"));
        r.put("smithing_table", List.of("iron_ingot x2", "oak_planks x4"));
        r.put("stonecutter", List.of("iron_ingot x1", "stone x3"));
        r.put("grindstone", List.of("stick x2", "stone_slab x1", "oak_planks x2"));
        r.put("cartography_table", List.of("paper x2", "oak_planks x4"));
        r.put("fletching_table", List.of("flint x2", "oak_planks x4"));
        r.put("loom", List.of("string x2", "oak_planks x2"));
        r.put("composter", List.of("oak_slab x7"));
        r.put("barrel", List.of("oak_planks x2", "oak_slab x6"));
        r.put("blast_furnace", List.of("iron_ingot x5", "furnace x1", "smooth_stone x3"));
        r.put("smoker", List.of("oak_log x4", "furnace x1"));
        r.put("lectern", List.of("oak_slab x4", "bookshelf x1"));
        r.put("bookshelf", List.of("oak_planks x6", "book x3"));
        r.put("book", List.of("paper x3", "leather x1"));
        r.put("paper", List.of("sugar_cane x3"));

        // === Combat ===
        r.put("shield", List.of("iron_ingot x1", "oak_planks x6"));
        r.put("bow", List.of("stick x3", "string x3"));
        r.put("crossbow", List.of("stick x3", "iron_ingot x1", "string x2", "tripwire_hook x1"));
        r.put("arrow", List.of("flint x1", "stick x1", "feather x1"));
        r.put("spectral_arrow", List.of("glowstone_dust x4", "arrow x1"));

        // === Common utility ===
        r.put("torch", List.of("coal x1", "stick x1"));
        r.put("soul_torch", List.of("coal x1", "stick x1", "soul_sand x1"));
        r.put("lantern", List.of("iron_nugget x8", "torch x1"));
        r.put("soul_lantern", List.of("iron_nugget x8", "soul_torch x1"));
        r.put("campfire", List.of("stick x3", "coal x1", "oak_log x3"));
        r.put("soul_campfire", List.of("stick x3", "soul_sand x1", "oak_log x3"));
        r.put("bed", List.of("white_wool x3", "oak_planks x3"));
        r.put("bucket", List.of("iron_ingot x3"));
        r.put("compass", List.of("iron_ingot x4", "redstone x1"));
        r.put("clock", List.of("gold_ingot x4", "redstone x1"));
        r.put("map", List.of("paper x8", "compass x1"));
        r.put("fishing_rod", List.of("stick x3", "string x2"));
        r.put("shears", List.of("iron_ingot x2"));
        r.put("lead", List.of("string x4", "slime_ball x1"));
        r.put("name_tag", List.of()); // not craftable - empty recipe means no fallback
        r.put("spyglass", List.of("copper_ingot x2", "amethyst_shard x1"));

        // === Building blocks ===
        r.put("oak_door", List.of("oak_planks x6"));
        r.put("spruce_door", List.of("spruce_planks x6"));
        r.put("birch_door", List.of("birch_planks x6"));
        r.put("jungle_door", List.of("jungle_planks x6"));
        r.put("acacia_door", List.of("acacia_planks x6"));
        r.put("dark_oak_door", List.of("dark_oak_planks x6"));
        r.put("iron_door", List.of("iron_ingot x6"));
        r.put("oak_fence", List.of("oak_planks x4", "stick x2"));
        r.put("spruce_fence", List.of("spruce_planks x4", "stick x2"));
        r.put("birch_fence", List.of("birch_planks x4", "stick x2"));
        r.put("oak_fence_gate", List.of("stick x4", "oak_planks x2"));
        r.put("spruce_fence_gate", List.of("stick x4", "spruce_planks x2"));
        r.put("ladder", List.of("stick x7"));
        r.put("oak_sign", List.of("oak_planks x6", "stick x1"));
        r.put("oak_boat", List.of("oak_planks x5"));
        r.put("glass_pane", List.of("glass x6"));
        r.put("iron_bars", List.of("iron_ingot x6"));
        r.put("oak_trapdoor", List.of("oak_planks x6"));
        r.put("iron_trapdoor", List.of("iron_ingot x4"));
        r.put("oak_stairs", List.of("oak_planks x6"));
        r.put("cobblestone_stairs", List.of("cobblestone x6"));
        r.put("stone_brick_stairs", List.of("stone_bricks x6"));
        r.put("oak_slab", List.of("oak_planks x3"));
        r.put("cobblestone_slab", List.of("cobblestone x3"));
        r.put("stone_slab", List.of("stone x3"));
        r.put("stone_bricks", List.of("stone x4"));
        r.put("cobblestone_wall", List.of("cobblestone x6"));

        // === Redstone ===
        r.put("piston", List.of("oak_planks x3", "cobblestone x4", "iron_ingot x1", "redstone x1"));
        r.put("sticky_piston", List.of("slime_ball x1", "piston x1"));
        r.put("observer", List.of("cobblestone x6", "redstone x2", "quartz x1"));
        r.put("dispenser", List.of("cobblestone x7", "bow x1", "redstone x1"));
        r.put("dropper", List.of("cobblestone x7", "redstone x1"));
        r.put("hopper", List.of("iron_ingot x5", "chest x1"));
        r.put("tripwire_hook", List.of("iron_ingot x1", "stick x1", "oak_planks x1"));
        r.put("lever", List.of("stick x1", "cobblestone x1"));
        r.put("stone_button", List.of("stone x1"));
        r.put("oak_button", List.of("oak_planks x1"));
        r.put("stone_pressure_plate", List.of("stone x2"));
        r.put("oak_pressure_plate", List.of("oak_planks x2"));
        r.put("repeater", List.of("redstone_torch x2", "redstone x1", "stone x3"));
        r.put("comparator", List.of("redstone_torch x3", "quartz x1", "stone x3"));
        r.put("redstone_torch", List.of("redstone x1", "stick x1"));
        r.put("rail", List.of("iron_ingot x6", "stick x1"));
        r.put("powered_rail", List.of("gold_ingot x6", "stick x1", "redstone x1"));
        r.put("detector_rail", List.of("iron_ingot x6", "stone_pressure_plate x1", "redstone x1"));
        r.put("activator_rail", List.of("iron_ingot x6", "stick x2", "redstone_torch x1"));
        r.put("tnt", List.of("gunpowder x5", "sand x4"));
        r.put("minecart", List.of("iron_ingot x5"));

        // === Leather armor ===
        r.put("leather_helmet", List.of("leather x5"));
        r.put("leather_chestplate", List.of("leather x8"));
        r.put("leather_leggings", List.of("leather x7"));
        r.put("leather_boots", List.of("leather x4"));

        // === Food ===
        r.put("golden_apple", List.of("gold_ingot x8", "apple x1"));
        r.put("golden_carrot", List.of("gold_nugget x8", "carrot x1"));
        r.put("cookie", List.of("wheat x2", "cocoa_beans x1")); // yields 8
        r.put("pumpkin_pie", List.of("pumpkin x1", "sugar x1", "egg x1"));
        r.put("mushroom_stew", List.of("red_mushroom x1", "brown_mushroom x1", "bowl x1"));
        r.put("bowl", List.of("oak_planks x3")); // yields 4

        // === Utility ===
        r.put("flint_and_steel", List.of("iron_ingot x1", "flint x1"));
        r.put("cauldron", List.of("iron_ingot x7"));
        r.put("netherite_ingot", List.of("netherite_scrap x4", "gold_ingot x4"));
        r.put("redstone_lamp", List.of("redstone x4", "glowstone x1"));
        r.put("ender_chest", List.of("obsidian x8", "ender_eye x1"));
        r.put("bricks", List.of("brick x4"));

        // === Nether wood planks ===
        r.put("crimson_planks", List.of("crimson_stem x1")); // yields 4
        r.put("warped_planks", List.of("warped_stem x1")); // yields 4

        // === Misc ===
        r.put("painting", List.of("stick x8", "white_wool x1"));
        r.put("item_frame", List.of("stick x8", "leather x1"));
        r.put("flower_pot", List.of("brick x3"));
        r.put("armor_stand", List.of("stick x6", "smooth_stone_slab x1"));
        r.put("cake", List.of("wheat x3", "sugar x2", "egg x1", "milk_bucket x3"));

        // Remove empty recipes (items that aren't actually craftable)
        r.entrySet().removeIf(e -> e.getValue().isEmpty());

        return Map.copyOf(r);
    }

    // Items that only need 2x2 grid (can craft in inventory)
    private static final List<String> INVENTORY_CRAFTABLE = List.of(
        "crafting_table", "torch", "soul_torch", "stick", "oak_planks", "birch_planks",
        "spruce_planks", "jungle_planks", "acacia_planks", "dark_oak_planks",
        "cherry_planks", "mangrove_planks", "oak_button", "stone_button",
        "oak_pressure_plate", "stone_pressure_plate", "iron_nugget", "gold_nugget",
        "iron_block", "gold_block", "diamond_block", "redstone_torch"
    );

    private String itemId;
    private String resolvedId;
    private int count;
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
            .knownFailures(FailureCode.NO_ITEM, FailureCode.NO_RECIPE, FailureCode.INVENTORY_FULL)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: if constructor had no item, try reading from ctx — update instance fields, no new instance
        if ((this.resolvedId == null || this.resolvedId.isBlank()) && ctx != null) {
            String ctxItem = ctx.itemId();
            if (ctxItem == null || ctxItem.isBlank()) {
                ctxItem = ctx.args().has("item") ? ctx.args().get("item").getAsString() : null;
            }
            if (ctxItem != null && !ctxItem.isBlank()) {
                this.itemId = ctxItem;
                this.resolvedId = resolveItemId(ctxItem);
                if (ctx.itemCount() > 0) this.count = ctx.itemCount();
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        if (this.craftedCount >= this.count) {
            return SkillResult.success("crafted " + this.craftedCount + " " + this.resolvedId);
        }

        // Resolve target item
        Identifier targetId = Identifier.of("minecraft", this.resolvedId);
        if (!Registries.ITEM.containsId(targetId)) {
            return SkillResult.failed(FailureCode.NO_ITEM, "unknown_item: " + this.resolvedId, false);
        }
        Item targetItem = Registries.ITEM.get(targetId);

        AiCompanionMod.LOGGER.info("[CRAFT] resolvedId='{}' targetItem='{}' attempted={}", this.resolvedId, Registries.ITEM.getId(targetItem).getPath(), this.attempted);

        // 1. Try RecipeGraphBuilder first (auto-built from MC RecipeManager, most accurate)
        dev.aicompanion.mod.data.RecipeGraphBuilder recipeGraph = dev.aicompanion.mod.data.RecipeGraphBuilder.getInstance();
        if (recipeGraph != null && recipeGraph.isReady()) {
            var graphNode = recipeGraph.findRecipe(this.resolvedId);
            if (graphNode.isPresent()) {
                var node = graphNode.get();
                // Convert RecipeGraphBuilder format to fallback format for execution
                List<String> graphIngredients = new ArrayList<>();
                for (var ing : node.ingredients()) {
                    graphIngredients.add(ing.itemId() + " x" + ing.count());
                }
                // Use RecipeGraph's needsCraftingTable (accurate — based on actual grid size)
                if (node.needsCraftingTable() && !hasCraftingTableNearby(companion)) {
                    return SkillResult.failed(FailureCode.NO_ITEM,
                        "crafting_table_required: need a crafting table within " + CRAFTING_TABLE_RANGE + " blocks to craft " + this.resolvedId, true);
                }
                AiCompanionMod.LOGGER.info("[CRAFT] Using RecipeGraph for '{}': {}", this.resolvedId, graphIngredients);
                return executeCraftWithFallback(companion, targetItem, graphIngredients);
            }
        }

        // RecipeGraph unavailable or has no entry — fall back to hardcoded check
        boolean needsTable = !INVENTORY_CRAFTABLE.contains(this.resolvedId);
        if (needsTable && !hasCraftingTableNearby(companion)) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "crafting_table_required: need a crafting table within " + CRAFTING_TABLE_RANGE + " blocks to craft " + this.resolvedId, true);
        }

        // 2. Fallback: hardcoded FALLBACK_RECIPES (backup for when graph isn't available)
        List<String> fallbackIngredients = FALLBACK_RECIPES.get(this.resolvedId);
        if (fallbackIngredients != null) {
            AiCompanionMod.LOGGER.info("[CRAFT] Using fallback recipe for '{}': {}", this.resolvedId, fallbackIngredients);
            return executeCraftWithFallback(companion, targetItem, fallbackIngredients);
        }

        // 3. Last resort: RecipeManager reflection
        RecipeManager recipeManager = serverWorld.getServer().getRecipeManager();
        Optional<RecipeMatch> recipeMatch = findRecipe(recipeManager, companion, targetItem);

        if (recipeMatch.isPresent()) {
            // Double-check the output matches what we want
            if (recipeMatch.get().output().getItem() == targetItem) {
                return executeCraftWithRecipeMatch(companion, targetItem, recipeMatch.get());
            }
        }

        return SkillResult.failed(FailureCode.NO_RECIPE, "no_recipe_found: " + this.resolvedId, false);
    }

    private SkillResult executeCraftWithRecipeMatch(CompanionEntity companion, Item targetItem, RecipeMatch recipe) {
        int remainingToCraft = this.count - this.craftedCount;
        int craftOperations = (int) Math.ceil((double) remainingToCraft / Math.max(1, recipe.output.getCount()));

        Map<Item, Integer> requiredItems = resolveRequiredItems(recipe.ingredients, craftOperations);
        if (requiredItems.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_RECIPE, "material_resolve_failed: " + this.resolvedId, false);
        }

        InventoryController inv = companion.getInventoryController();

        // Check materials availability
        List<String> missing = new ArrayList<>();
        for (Map.Entry<Item, Integer> entry : requiredItems.entrySet()) {
            int available = inv.getCount(entry.getKey());
            if (available < entry.getValue()) {
                int deficit = entry.getValue() - available;
                String itemName = Registries.ITEM.getId(entry.getKey()).getPath();
                missing.add(itemName + " " + deficit + "개 부족 (필요 " + entry.getValue() + ", 보유 " + available + ")");
            }
        }
        if (!missing.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "missing_materials: " + String.join(", ", missing), true);
        }

        // Consume materials
        for (Map.Entry<Item, Integer> entry : requiredItems.entrySet()) {
            inv.consume(entry.getKey(), entry.getValue());
        }

        // Create output
        int producedCount = recipe.output.getCount() * craftOperations;
        int countBefore = inv.getCount(targetItem);
        inv.add(new ItemStack(targetItem, producedCount));
        int countAfter = inv.getCount(targetItem);
        companion.swingHand(Hand.MAIN_HAND);

        // Post-craft verification: ensure item actually entered inventory
        int actuallyAdded = countAfter - countBefore;
        if (actuallyAdded <= 0) {
            AiCompanionMod.LOGGER.warn("[CRAFT] Post-craft verification failed: {} not added to inventory (before={}, after={})", this.resolvedId, countBefore, countAfter);
            return SkillResult.failed(FailureCode.INVENTORY_FULL,
                "craft_output_lost: " + this.resolvedId + " could not be added to inventory (inventory full?)", true);
        }
        this.craftedCount += actuallyAdded;
        if (actuallyAdded < producedCount) {
            AiCompanionMod.LOGGER.warn("[CRAFT] Partial craft: expected {} but only {} added to inventory", producedCount, actuallyAdded);
        }

        if (this.craftedCount >= this.count) {
            return SkillResult.success("crafted " + this.craftedCount + " " + this.resolvedId);
        }
        return SkillResult.running("crafting " + this.resolvedId + " " + this.craftedCount + "/" + this.count, (float) this.craftedCount / this.count);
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
            return SkillResult.failed(FailureCode.NO_RECIPE, "fallback_recipe_parse_failed: " + this.resolvedId, false);
        }

        AiCompanionMod.LOGGER.info("[CRAFT] Chain: attempting main item {} with {} ingredients", this.resolvedId, required.size());

        // Step 1: Determine total deficit for each ingredient (considering all ingredients together).
        // We must craft sub-materials for ALL deficits BEFORE consuming anything,
        // so that sub-crafting for ingredient B doesn't consume materials needed for ingredient A.
        Map<Item, Integer> deficits = new LinkedHashMap<>();
        for (Map.Entry<Item, Integer> entry : required.entrySet()) {
            int available = inv.getCount(entry.getKey());
            AiCompanionMod.LOGGER.info("[CRAFT] Material check: {} need={} have={}", Registries.ITEM.getId(entry.getKey()).getPath(), entry.getValue(), available);
            if (available < entry.getValue()) {
                deficits.put(entry.getKey(), entry.getValue() - available);
            }
        }

        // Step 2: Auto-craft sub-materials for each deficit.
        // Process in order so earlier sub-crafts (e.g. oak_planks from oak_log) make
        // materials available for later ones (e.g. sticks from oak_planks).
        for (Map.Entry<Item, Integer> defEntry : deficits.entrySet()) {
            String subItemId = Registries.ITEM.getId(defEntry.getKey()).getPath();
            int deficit = defEntry.getValue();
            int crafted = autoCraftSubMaterial(companion, inv, subItemId, deficit);
            AiCompanionMod.LOGGER.info("[CRAFT] Chain: sub-crafted {} of {}, now attempting main item {}", crafted, subItemId, this.resolvedId);
        }

        // Step 3: Re-verify all materials are now available after sub-crafting.
        for (Map.Entry<Item, Integer> entry : required.entrySet()) {
            int available = inv.getCount(entry.getKey());
            if (available < entry.getValue()) {
                int finalDeficit = entry.getValue() - available;
                String itemName = Registries.ITEM.getId(entry.getKey()).getPath();
                missing.add(itemName + " " + finalDeficit + "개 부족 (필요 " + entry.getValue() + ", 보유 " + available + ")");
            }
        }
        if (!missing.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                "missing_materials: " + String.join(", ", missing), true);
        }

        AiCompanionMod.LOGGER.info("[CRAFT] Chain: all materials verified, consuming and producing {}", this.resolvedId);

        // Consume materials
        for (Map.Entry<Item, Integer> entry : required.entrySet()) {
            inv.consume(entry.getKey(), entry.getValue());
        }

        // Create output — use RecipeGraph outputCount when available
        int outputCount = 1;
        dev.aicompanion.mod.data.RecipeGraphBuilder rgForOutput = dev.aicompanion.mod.data.RecipeGraphBuilder.getInstance();
        if (rgForOutput != null && rgForOutput.isReady()) {
            var nodeOpt = rgForOutput.findRecipe(this.resolvedId);
            if (nodeOpt.isPresent()) {
                outputCount = Math.max(1, nodeOpt.get().outputCount());
            }
        }
        int countBefore = inv.getCount(targetItem);
        inv.add(new ItemStack(targetItem, outputCount));
        int countAfter = inv.getCount(targetItem);
        companion.swingHand(Hand.MAIN_HAND);

        // Post-craft verification: ensure item actually entered inventory
        int actuallyAdded = countAfter - countBefore;
        if (actuallyAdded <= 0) {
            AiCompanionMod.LOGGER.warn("[CRAFT] Post-craft verification failed: {} not added to inventory (before={}, after={})", this.resolvedId, countBefore, countAfter);
            return SkillResult.failed(FailureCode.INVENTORY_FULL,
                "craft_output_lost: " + this.resolvedId + " could not be added to inventory (inventory full?)", true);
        }
        this.craftedCount += actuallyAdded;
        AiCompanionMod.LOGGER.info("[CRAFT] Successfully crafted {} (resolvedId={}, targetItem={})", this.craftedCount, this.resolvedId, Registries.ITEM.getId(targetItem).getPath());

        if (this.craftedCount >= this.count) {
            return SkillResult.success("crafted " + this.craftedCount + " " + this.resolvedId);
        }
        return SkillResult.running("crafting " + this.resolvedId + " " + this.craftedCount + "/" + this.count, (float) this.craftedCount / this.count);
    }

    /**
     * Auto-craft a sub-material (1 level deep).
     * Consults RecipeGraph first for accurate output counts, then falls back to FALLBACK_RECIPES.
     * e.g. need oak_planks but have oak_log → craft oak_planks from oak_log.
     * Returns the number of items successfully crafted.
     */
    private static int autoCraftSubMaterial(CompanionEntity companion, InventoryController inv, String subItemId, int needed) {
        // Try RecipeGraph first
        List<String> subRecipe = null;
        int outputPerCraft = 1;
        dev.aicompanion.mod.data.RecipeGraphBuilder rg = dev.aicompanion.mod.data.RecipeGraphBuilder.getInstance();
        if (rg != null && rg.isReady()) {
            var node = rg.findRecipe(subItemId);
            if (node.isPresent()) {
                subRecipe = new ArrayList<>();
                for (var ing : node.get().ingredients()) {
                    subRecipe.add(ing.itemId() + " x" + ing.count());
                }
                outputPerCraft = Math.max(1, node.get().outputCount());
            }
        }
        // Fallback to hardcoded recipes
        if (subRecipe == null) {
            subRecipe = FALLBACK_RECIPES.get(subItemId);
            if (subRecipe == null) return 0;
            // Hardcoded output counts for common sub-materials
            outputPerCraft = subItemId.endsWith("_planks") ? 4 : subItemId.equals("stick") ? 4 : 1;
        }

        int totalCrafted = 0;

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

    @Override
    public void cancel() {
        this.craftedCount = 0;
        this.attempted = false;
    }
}
