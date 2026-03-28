package dev.aicompanion.mod.skill.impl;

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
import net.minecraft.block.FurnaceBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;

/**
 * Finds a furnace (or places one), inserts items + fuel, waits for smelting, collects output.
 * Uses proper furnace slot manipulation: 0=input, 1=fuel, 2=output.
 * Consumes materials from companion inventory.
 */
public final class SmeltSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SCAN_RADIUS = 16;
    private static final int SMELT_TICKS_PER_ITEM = 200;

    // Fuel items ordered by preference (from SmeltItemTool)
    private static final List<Item> FUEL_ITEMS = List.of(
        Items.COAL,
        Items.CHARCOAL,
        Items.COAL_BLOCK,
        Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS,
        Items.ACACIA_PLANKS, Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS,
        Items.BAMBOO_PLANKS, Items.CRIMSON_PLANKS, Items.WARPED_PLANKS,
        Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.JUNGLE_LOG,
        Items.ACACIA_LOG, Items.DARK_OAK_LOG, Items.MANGROVE_LOG, Items.CHERRY_LOG,
        Items.STICK, Items.BAMBOO,
        Items.BLAZE_ROD, Items.DRIED_KELP_BLOCK, Items.LAVA_BUCKET
    );

    // Complete smelting recipe map (input -> output)
    private static final Map<Item, Item> SMELT_RECIPES = Map.ofEntries(
        Map.entry(Items.RAW_IRON, Items.IRON_INGOT),
        Map.entry(Items.RAW_GOLD, Items.GOLD_INGOT),
        Map.entry(Items.RAW_COPPER, Items.COPPER_INGOT),
        Map.entry(Items.IRON_ORE, Items.IRON_INGOT),
        Map.entry(Items.GOLD_ORE, Items.GOLD_INGOT),
        Map.entry(Items.COPPER_ORE, Items.COPPER_INGOT),
        Map.entry(Items.DEEPSLATE_IRON_ORE, Items.IRON_INGOT),
        Map.entry(Items.DEEPSLATE_GOLD_ORE, Items.GOLD_INGOT),
        Map.entry(Items.DEEPSLATE_COPPER_ORE, Items.COPPER_INGOT),
        Map.entry(Items.SAND, Items.GLASS),
        Map.entry(Items.RED_SAND, Items.GLASS),
        Map.entry(Items.COBBLESTONE, Items.STONE),
        Map.entry(Items.CLAY_BALL, Items.BRICK),
        Map.entry(Items.NETHERRACK, Items.NETHER_BRICK),
        Map.entry(Items.WET_SPONGE, Items.SPONGE),
        Map.entry(Items.BEEF, Items.COOKED_BEEF),
        Map.entry(Items.PORKCHOP, Items.COOKED_PORKCHOP),
        Map.entry(Items.CHICKEN, Items.COOKED_CHICKEN),
        Map.entry(Items.MUTTON, Items.COOKED_MUTTON),
        Map.entry(Items.RABBIT, Items.COOKED_RABBIT),
        Map.entry(Items.COD, Items.COOKED_COD),
        Map.entry(Items.SALMON, Items.COOKED_SALMON),
        Map.entry(Items.POTATO, Items.BAKED_POTATO),
        Map.entry(Items.KELP, Items.DRIED_KELP),
        Map.entry(Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP),
        Map.entry(Items.COAL_ORE, Items.COAL),
        Map.entry(Items.DEEPSLATE_COAL_ORE, Items.COAL),
        Map.entry(Items.DIAMOND_ORE, Items.DIAMOND),
        Map.entry(Items.DEEPSLATE_DIAMOND_ORE, Items.DIAMOND),
        Map.entry(Items.EMERALD_ORE, Items.EMERALD),
        Map.entry(Items.DEEPSLATE_EMERALD_ORE, Items.EMERALD),
        Map.entry(Items.LAPIS_ORE, Items.LAPIS_LAZULI),
        Map.entry(Items.DEEPSLATE_LAPIS_ORE, Items.LAPIS_LAZULI),
        Map.entry(Items.REDSTONE_ORE, Items.REDSTONE),
        Map.entry(Items.DEEPSLATE_REDSTONE_ORE, Items.REDSTONE),
        Map.entry(Items.NETHER_GOLD_ORE, Items.GOLD_INGOT),
        Map.entry(Items.NETHER_QUARTZ_ORE, Items.QUARTZ)
    );

    // Korean alias -> smeltable item IDs
    private static final Map<String, List<String>> ALIASES = Map.ofEntries(
        Map.entry("철", List.of("raw_iron")),
        Map.entry("철광석", List.of("raw_iron")),
        Map.entry("금", List.of("raw_gold")),
        Map.entry("금광석", List.of("raw_gold")),
        Map.entry("구리", List.of("raw_copper")),
        Map.entry("모래", List.of("sand")),
        Map.entry("고기", List.of("beef", "porkchop", "chicken", "mutton", "rabbit", "cod", "salmon")),
        Map.entry("소고기", List.of("beef")),
        Map.entry("돼지고기", List.of("porkchop")),
        Map.entry("닭고기", List.of("chicken")),
        Map.entry("양고기", List.of("mutton")),
        Map.entry("감자", List.of("potato")),
        Map.entry("대구", List.of("cod")),
        Map.entry("연어", List.of("salmon")),
        Map.entry("조약돌", List.of("cobblestone")),
        Map.entry("raw_iron", List.of("raw_iron")),
        Map.entry("raw_gold", List.of("raw_gold")),
        Map.entry("raw_copper", List.of("raw_copper")),
        Map.entry("sand", List.of("sand"))
    );

    private final String itemId;
    private final List<String> resolvedIds;
    private final int targetCount;
    private int smeltedCount;
    private BlockPos furnacePos;
    private State state = State.FIND_FURNACE;
    private long insertTick; // tick when items were inserted (for timing)
    private int pendingCount; // how many items are currently in the furnace

    private enum State {
        FIND_FURNACE, MOVE_TO_FURNACE, INSERT_ITEMS, WAIT_SMELT, COLLECT
    }

    public SmeltSkill(String item, int count) {
        this.itemId = item;
        this.resolvedIds = resolveIds(item);
        this.targetCount = count;
    }

    @Override
    public String name() { return "smelt"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("smelt")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(2400)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: read item/count from ctx if constructor had none
        if ((this.itemId == null || this.itemId.isBlank()) && ctx != null) {
            String ctxItem = ctx.itemId();
            if (ctxItem == null || ctxItem.isBlank()) {
                ctxItem = ctx.args().has("item") ? ctx.args().get("item").getAsString() : null;
            }
            if (ctxItem != null && !ctxItem.isBlank()) {
                return new SmeltSkill(ctxItem, ctx.itemCount() > 0 ? ctx.itemCount() : this.targetCount).tick(companion);
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.EXCEPTION, "not_server_world", false);
        }

        return switch (this.state) {
            case FIND_FURNACE -> {
                this.furnacePos = findFurnace(companion, serverWorld);
                if (this.furnacePos == null) {
                    // Try to place a furnace from inventory
                    InventoryController placeInv = companion.getInventoryController();
                    if (placeInv != null && placeInv.consume(Items.FURNACE, 1)) {
                        BlockPos placePos = companion.getBlockPos().offset(companion.getHorizontalFacing(), 1);
                        if (serverWorld.getBlockState(placePos).isAir()) {
                            companion.swingHand(Hand.MAIN_HAND);
                            serverWorld.setBlockState(placePos, Blocks.FURNACE.getDefaultState());
                            this.furnacePos = placePos;
                            this.state = State.MOVE_TO_FURNACE;
                            yield SkillResult.running("placed furnace", 0.05f);
                        } else {
                            // Return furnace to inventory if placement failed
                            placeInv.add(new ItemStack(Items.FURNACE, 1));
                        }
                    }
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "no_furnace_nearby (need a furnace block or a placed furnace)", true);
                }
                this.state = State.MOVE_TO_FURNACE;
                yield SkillResult.running("found furnace", 0.05f);
            }
            case MOVE_TO_FURNACE -> {
                double distSq = companion.squaredDistanceTo(
                    furnacePos.getX() + 0.5, furnacePos.getY(), furnacePos.getZ() + 0.5);
                if (distSq > REACH_SQ) {
                    companion.getNavigation().startMovingTo(
                        furnacePos.getX() + 0.5, furnacePos.getY(), furnacePos.getZ() + 0.5, 1.0);
                    yield SkillResult.running("moving to furnace", 0.08f);
                }
                this.state = State.INSERT_ITEMS;
                yield SkillResult.running("at furnace", 0.1f);
            }
            case INSERT_ITEMS -> {
                BlockEntity blockEntity = serverWorld.getBlockEntity(furnacePos);
                if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "furnace_not_accessible", true);
                }

                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }

                // Find input item from companion inventory
                Item inputItem = findInputItemFromInventory(inv);
                if (inputItem == null) {
                    if (this.smeltedCount > 0) {
                        yield SkillResult.success("smelted " + this.smeltedCount + " (no more input)");
                    }
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_smeltable_item_in_inventory", true);
                }

                // Check if furnace input slot is available
                ItemStack currentInput = furnace.getStack(0);
                if (!currentInput.isEmpty() && !currentInput.isOf(inputItem)) {
                    yield SkillResult.failed(FailureCode.INVENTORY_FULL, "furnace_input_slot_occupied", true);
                }

                // Determine how many to insert
                int available = inv.getCount(inputItem);
                int remaining = this.targetCount - this.smeltedCount;
                int insertable = Math.min(available, remaining);
                if (!currentInput.isEmpty()) {
                    insertable = Math.min(insertable, currentInput.getMaxCount() - currentInput.getCount());
                }
                if (insertable <= 0) {
                    yield SkillResult.failed(FailureCode.INVENTORY_FULL, "cannot_insert_more", true);
                }

                // Check and insert fuel if needed
                boolean needsFuel = furnace.getStack(1).isEmpty();
                if (needsFuel) {
                    Item fuelItem = findAvailableFuel(inv);
                    if (fuelItem == null) {
                        yield SkillResult.failed(FailureCode.NO_ITEM, "no_fuel_available (need coal, charcoal, planks, etc.)", true);
                    }
                    // Consume fuel from inventory and place in furnace
                    if (!inv.consume(fuelItem, 1)) {
                        yield SkillResult.failed(FailureCode.EXCEPTION, "fuel_consume_failed", true);
                    }
                    furnace.setStack(1, new ItemStack(fuelItem, 1));
                }

                // Consume input from companion inventory
                if (!inv.consume(inputItem, insertable)) {
                    yield SkillResult.failed(FailureCode.EXCEPTION, "input_consume_failed", true);
                }

                // Place input in furnace slot 0
                ItemStack queuedInput = currentInput.isEmpty()
                    ? new ItemStack(inputItem, insertable)
                    : currentInput.copy();
                if (!currentInput.isEmpty()) {
                    queuedInput.increment(insertable);
                }
                furnace.setStack(0, queuedInput);
                furnace.markDirty();

                companion.swingHand(Hand.MAIN_HAND);
                this.pendingCount = insertable;
                this.insertTick = serverWorld.getTime();
                this.state = State.WAIT_SMELT;
                yield SkillResult.running("inserted " + insertable + " items into furnace", Math.min(0.99f, (float) this.smeltedCount / this.targetCount + 0.1f));
            }
            case WAIT_SMELT -> {
                BlockEntity blockEntity = serverWorld.getBlockEntity(furnacePos);
                if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "furnace_disappeared", true);
                }

                // Check output slot
                ItemStack output = furnace.getStack(2);
                if (!output.isEmpty()) {
                    this.state = State.COLLECT;
                    yield SkillResult.running("smelting done, collecting", Math.min(0.99f, (float) this.smeltedCount / this.targetCount + 0.05f));
                }

                // Check if input slot is empty (all items smelted, output collected by someone else or stacked)
                ItemStack input = furnace.getStack(0);
                if (input.isEmpty() && output.isEmpty()) {
                    // Smelting might be complete but output was auto-collected
                    // or furnace was emptied externally
                    this.state = State.INSERT_ITEMS;
                    yield SkillResult.running("furnace empty, re-checking " + this.smeltedCount + "/" + this.targetCount, Math.min(0.99f, (float) this.smeltedCount / this.targetCount));
                }

                // Estimate remaining time
                long elapsed = serverWorld.getTime() - this.insertTick;
                long estimatedTotal = (long) this.pendingCount * SMELT_TICKS_PER_ITEM;
                long remaining = Math.max(0, estimatedTotal - elapsed);

                // Check if fuel ran out (input still present but no fuel)
                if (furnace.getStack(1).isEmpty() && !input.isEmpty()) {
                    // Try to add more fuel
                    InventoryController inv = companion.getInventoryController();
                    if (inv != null) {
                    Item fuelItem = findAvailableFuel(inv);
                    if (fuelItem != null && inv.consume(fuelItem, 1)) {
                        furnace.setStack(1, new ItemStack(fuelItem, 1));
                        furnace.markDirty();
                    }
                    }
                }

                float smeltProgress = estimatedTotal > 0 ? Math.min(0.99f, (float)(this.smeltedCount * SMELT_TICKS_PER_ITEM + elapsed) / (this.targetCount * SMELT_TICKS_PER_ITEM)) : 0.5f;
                yield SkillResult.running("waiting for smelt " + this.smeltedCount + "/" + this.targetCount + " (~" + (remaining / 20) + "s left)", smeltProgress);
            }
            case COLLECT -> {
                BlockEntity blockEntity = serverWorld.getBlockEntity(furnacePos);
                if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "furnace_disappeared", true);
                }

                // Collect output from slot 2
                ItemStack output = furnace.getStack(2);
                if (!output.isEmpty()) {
                    int collected = output.getCount();
                    InventoryController collectInv = companion.getInventoryController();
                    if (collectInv == null) {
                        yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                    }
                    collectInv.add(output.copy());
                    furnace.setStack(2, ItemStack.EMPTY);
                    furnace.markDirty();
                    companion.swingHand(Hand.MAIN_HAND);
                    this.smeltedCount += collected;
                }

                if (this.smeltedCount >= this.targetCount) {
                    yield SkillResult.success("smelted " + this.smeltedCount + " " + this.itemId);
                }

                // More items to smelt? Go back to insert
                this.state = State.INSERT_ITEMS;
                yield SkillResult.running("collected, continuing " + this.smeltedCount + "/" + this.targetCount, Math.min(0.99f, (float) this.smeltedCount / this.targetCount));
            }
        };
    }

    // --- Furnace search (supports all furnace types) ---

    private BlockPos findFurnace(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockEntity be = world.getBlockEntity(pos);
                    if (be instanceof AbstractFurnaceBlockEntity) {
                        double dist = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        if (dist < nearestDist) {
                            nearestDist = dist;
                            nearest = pos;
                        }
                    }
                }
            }
        }
        return nearest;
    }

    // --- Fuel management (from SmeltItemTool) ---

    private Item findAvailableFuel(InventoryController inv) {
        for (Item fuel : FUEL_ITEMS) {
            if (inv.getCount(fuel) > 0) {
                return fuel;
            }
        }
        return null;
    }

    // --- Input item resolution ---

    private Item findInputItemFromInventory(InventoryController inv) {
        for (String id : this.resolvedIds) {
            Identifier identifier = Identifier.of("minecraft", id);
            if (!Registries.ITEM.containsId(identifier)) continue;
            Item item = Registries.ITEM.get(identifier);
            if (item != Items.AIR && inv.getCount(item) > 0) {
                // Verify this item has a smelting result
                if (SMELT_RECIPES.containsKey(item)) {
                    return item;
                }
            }
        }
        // Fallback: try any item in resolved list that exists
        for (String id : this.resolvedIds) {
            Identifier identifier = Identifier.of("minecraft", id);
            if (!Registries.ITEM.containsId(identifier)) continue;
            Item item = Registries.ITEM.get(identifier);
            if (item != Items.AIR && inv.getCount(item) > 0) {
                return item;
            }
        }
        return null;
    }

    /** Get the smelting result for an input item, or null if unknown. */
    public static Item getSmeltResult(Item input) {
        return SMELT_RECIPES.get(input);
    }

    private static List<String> resolveIds(String input) {
        if (ALIASES.containsKey(input)) return ALIASES.get(input);
        for (var entry : ALIASES.entrySet()) {
            if (input.contains(entry.getKey()) || entry.getKey().contains(input)) {
                return entry.getValue();
            }
        }
        return List.of(input);
    }
}
