package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.worldmodel.ManipulationEngine;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class StoreSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SCAN_RADIUS = 16;

    private BlockPos chestPos;

    @Override
    public String name() { return "store"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("store")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.TARGET_GONE, FailureCode.INVENTORY_FULL)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // Resolve item filter and target pos from ctx
        String itemFilter = "";
        int itemCount = 0;
        JsonObject args = ctx.args();
        if (args != null) {
            if (args.has("item")) itemFilter = args.get("item").getAsString();
            if (args.has("count")) itemCount = args.get("count").getAsInt();
        }

        // Resolve chest position from ctx.targetPos or scan (smart: prefer matching chests)
        if (this.chestPos == null) {
            if (ctx.hasTargetPos()) {
                BlockEntity be = serverWorld.getBlockEntity(ctx.targetPos());
                if (toInventory(be) != null) {
                    this.chestPos = ctx.targetPos().toImmutable();
                }
            }
            if (this.chestPos == null) {
                this.chestPos = findChestForItem(companion, itemFilter);
            }
            if (this.chestPos == null) {
                return SkillResult.failed(FailureCode.TARGET_GONE, "no_chest_nearby", true);
            }
        }

        // Navigate to chest
        double distSq = companion.squaredDistanceTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.0);
            companion.getLookControl().lookAt(chestPos.getX() + 0.5, chestPos.getY() + 0.5, chestPos.getZ() + 0.5);
            return SkillResult.running("moving to chest", 0.3f);
        }

        // Interact with block (ManipulationEngine animation + validation)
        ManipulationEngine storeEngine = getManipulationEngine(companion);
        if (storeEngine != null) {
            storeEngine.interactWithBlock(companion, serverWorld, this.chestPos);
        }

        // BlockEntity -> Inventory cast
        Inventory containerInventory = toInventory(serverWorld.getBlockEntity(this.chestPos));
        if (containerInventory == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "cannot_open_chest", true);
        }

        // Move hand items to inventory first so they can be stored
        InventoryController inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }
        moveHandItemsToInventory(companion, inv);

        // Pre-check: does the chest have any free space?
        boolean chestHasSpace = false;
        for (int slot = 0; slot < containerInventory.size(); slot++) {
            ItemStack slotStack = containerInventory.getStack(slot);
            if (slotStack.isEmpty() || slotStack.getCount() < slotStack.getMaxCount()) {
                chestHasSpace = true;
                break;
            }
        }
        if (!chestHasSpace) {
            return SkillResult.failed(FailureCode.INVENTORY_FULL, "chest_full", true);
        }

        // Pre-check: does the companion have items to store?
        boolean hasMatchingItems = inv.countMatchingTarget(itemFilter) > 0;
        if (!hasMatchingItems && !itemFilter.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_matching_items_in_inventory", true);
        }

        // Snapshot inventory state before transfer for verification
        int invCountBefore = inv.totalItemCount();

        // InventoryController: slot-by-slot transfer + markDirty()
        boolean stored = inv.storeMatchingInInventory(containerInventory, itemFilter, itemCount);

        companion.swingHand(Hand.MAIN_HAND);

        if (!stored) {
            return SkillResult.failed(FailureCode.NO_ITEM, "nothing_to_store", true);
        }

        // Post-transfer verification: confirm items actually left the inventory
        int invCountAfter = inv.totalItemCount();
        if (invCountAfter >= invCountBefore) {
            return SkillResult.failed(FailureCode.VERIFICATION_FAILED, "store_verification_failed", true);
        }

        // Remember this chest location with its storage category
        String category = itemFilter.isEmpty() ? "general" : categorizeItem(itemFilter);
        rememberChest(this.chestPos, category, serverWorld.getTime());

        // Also register full container contents for future smart lookups
        Inventory updatedInv = toInventory(serverWorld.getBlockEntity(this.chestPos));
        if (updatedInv != null) {
            registerContainerContents(companion, this.chestPos, updatedInv);
        }

        return SkillResult.success("stored items at " + chestPos.toShortString());
    }

    /**
     * Move items from main hand and off hand into the companion's InventoryController
     * so they can be included in the store operation.
     */
    private void moveHandItemsToInventory(CompanionEntity companion, InventoryController inv) {
        if (inv == null) return;

        // Main hand
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty()) {
            inv.add(mainHand.copy());
            companion.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        }

        // Off hand
        ItemStack offHand = companion.getStackInHand(Hand.OFF_HAND);
        if (!offHand.isEmpty()) {
            inv.add(offHand.copy());
            companion.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
        }
    }

    /** Returns the ManipulationEngine from the companion's brain, or null if unavailable. */
    private static ManipulationEngine getManipulationEngine(CompanionEntity companion) {
        try {
            var brain = companion.getBrainV2();
            return brain != null ? brain.manipulationEngine() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private BlockPos findChest(CompanionEntity companion) {
        return findChestForItem(companion, "");
    }

    /**
     * Find the best chest for storing the given item.
     * Prefers chests that already contain similar items (smart sorting).
     * Falls back to nearest empty chest, then nearest any chest.
     */
    private BlockPos findChestForItem(CompanionEntity companion, String itemFilter) {
        // Check remembered chests first if we have a category
        if (itemFilter != null && !itemFilter.isEmpty()) {
            String category = categorizeItem(itemFilter);
            Optional<BlockPos> remembered = findChestByCategory(category, companion.getBlockPos());
            if (remembered.isPresent()) {
                // Verify it still exists
                BlockEntity be = companion.getWorld().getBlockEntity(remembered.get());
                if (toInventory(be) != null) {
                    return remembered.get();
                }
            }
        }

        // perception next
        BlockPos perceptionPos = companion.getPerceptionSnapshot().nearestContainerPos().orElse(null);
        if (perceptionPos != null) {
            return perceptionPos;
        }

        // Direct scan: find all containers, pick best match
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        BlockPos bestMatch = null;
        double bestMatchDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(
            center.add(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS),
            center.add(SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS)
        )) {
            BlockEntity be = companion.getWorld().getBlockEntity(pos);
            Inventory inv = toInventory(be);
            if (inv == null) {
                continue;
            }
            double dist = center.getSquaredDistance(pos);

            // Track nearest overall
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = pos.toImmutable();
            }

            // If item filter is set, prefer chests containing similar items
            if (itemFilter != null && !itemFilter.isEmpty() && dist < bestMatchDist) {
                if (containerHasSimilarItems(inv, itemFilter)) {
                    bestMatchDist = dist;
                    bestMatch = pos.toImmutable();
                }
            }

            // Register this chest in memory for future lookups
            registerContainerContents(companion, pos.toImmutable(), inv);
        }

        // Prefer matching chest, fall back to nearest
        return bestMatch != null ? bestMatch : nearest;
    }

    /** Check if a container has items similar to the given filter. */
    private static boolean containerHasSimilarItems(Inventory inv, String filter) {
        String category = categorizeItem(filter);
        for (int slot = 0; slot < inv.size(); slot++) {
            ItemStack stack = inv.getStack(slot);
            if (!stack.isEmpty()) {
                String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                if (categorizeItem(itemId).equals(category)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Categorize an item name into broad storage categories. Package-visible for TakeSkill. */
    static String categorizeItem(String itemName) {
        if (itemName == null || itemName.isEmpty()) return "general";
        String n = itemName.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("ore") || n.contains("raw_") || n.contains("ingot") || n.contains("nugget")
                || n.contains("diamond") || n.contains("emerald") || n.contains("coal")
                || n.contains("lapis") || n.contains("redstone") || n.contains("copper")
                || n.contains("gold") || n.contains("iron") || n.contains("netherite")) return "ore";
        if (n.contains("food") || n.contains("bread") || n.contains("steak") || n.contains("pork")
                || n.contains("chicken") || n.contains("apple") || n.contains("carrot")
                || n.contains("potato") || n.contains("beef") || n.contains("mutton")
                || n.contains("rabbit") || n.contains("cod") || n.contains("salmon")
                || n.contains("cookie") || n.contains("pie") || n.contains("cake")
                || n.contains("melon_slice") || n.contains("berries")) return "food";
        if (n.contains("log") || n.contains("planks") || n.contains("stick") || n.contains("wood")
                || n.contains("stripped")) return "wood";
        if (n.contains("stone") || n.contains("cobble") || n.contains("brick")
                || n.contains("sand") || n.contains("gravel") || n.contains("dirt")
                || n.contains("clay") || n.contains("granite") || n.contains("diorite")
                || n.contains("andesite") || n.contains("deepslate")) return "building";
        if (n.contains("sword") || n.contains("pickaxe") || n.contains("axe") || n.contains("shovel")
                || n.contains("hoe") || n.contains("bow") || n.contains("crossbow")
                || n.contains("shield") || n.contains("helmet") || n.contains("chestplate")
                || n.contains("leggings") || n.contains("boots")) return "equipment";
        if (n.contains("seed") || n.contains("sapling") || n.contains("wheat")
                || n.contains("beetroot") || n.contains("bone_meal")) return "farming";
        if (n.contains("potion") || n.contains("bottle") || n.contains("arrow")) return "combat_supplies";
        return "general";
    }

    /** Register the contents of a container into memory for future chest lookups. */
    private static void registerContainerContents(CompanionEntity companion, BlockPos pos, Inventory inv) {
        if (inv == null) return;
        // Determine dominant category in container
        java.util.Map<String, Integer> categoryCounts = new java.util.LinkedHashMap<>();
        for (int slot = 0; slot < inv.size(); slot++) {
            ItemStack stack = inv.getStack(slot);
            if (!stack.isEmpty()) {
                String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                String cat = categorizeItem(itemId);
                categoryCounts.merge(cat, stack.getCount(), Integer::sum);
            }
        }
        // Remember chest with its dominant category
        String dominant = categoryCounts.entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .map(java.util.Map.Entry::getKey)
            .orElse("general");
        long tick = companion.getWorld() instanceof ServerWorld sw ? sw.getTime() : 0L;
        rememberChest(pos, dominant, tick);
    }

    private static Inventory toInventory(BlockEntity blockEntity) {
        if (blockEntity instanceof ChestBlockEntity chest) return chest;
        if (blockEntity instanceof BarrelBlockEntity barrel) return barrel;
        return null;
    }

    // ================================================================
    // Persistent chest location memory (shared between StoreSkill and TakeSkill)
    // ================================================================

    private static final int MAX_STORED_LOCATIONS = 50;

    /** Shared remembered chest locations (across all StoreSkill/TakeSkill instances, intentionally global). */
    private static final Map<BlockPos, ChestMemoryEntry> CHEST_MEMORY = new LinkedHashMap<>();

    private record ChestMemoryEntry(BlockPos pos, String category, long lastAccessTick) {}

    /**
     * Remember a chest location with a category (e.g. "ore", "food", "general").
     */
    public static void rememberChest(BlockPos pos, String category, long currentTick) {
        if (pos == null || category == null || category.isBlank()) return;
        CHEST_MEMORY.put(pos.toImmutable(), new ChestMemoryEntry(pos.toImmutable(), category, currentTick));
        while (CHEST_MEMORY.size() > MAX_STORED_LOCATIONS) {
            BlockPos oldest = CHEST_MEMORY.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().lastAccessTick()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest == null) break;
            CHEST_MEMORY.remove(oldest);
        }
    }

    /**
     * Find a remembered chest by category, preferring the nearest one.
     */
    public static Optional<BlockPos> findChestByCategory(String category, BlockPos nearPos) {
        if (category == null || category.isBlank()) return Optional.empty();
        return CHEST_MEMORY.values().stream()
            .filter(entry -> entry.category().equals(category))
            .sorted(nearPos == null
                ? Comparator.comparingLong(ChestMemoryEntry::lastAccessTick).reversed()
                : Comparator.comparingDouble((ChestMemoryEntry entry) -> entry.pos().getSquaredDistance(nearPos))
                    .thenComparing(Comparator.comparingLong(ChestMemoryEntry::lastAccessTick).reversed()))
            .map(ChestMemoryEntry::pos)
            .findFirst()
            .map(BlockPos::toImmutable);
    }

    /**
     * Get all remembered chest positions.
     */
    public static List<BlockPos> allKnownChests() {
        return CHEST_MEMORY.values().stream()
            .sorted(Comparator.comparingLong(ChestMemoryEntry::lastAccessTick).reversed())
            .map(ChestMemoryEntry::pos)
            .distinct()
            .toList();
    }

    /**
     * Get counts of remembered chests by category.
     */
    public static Map<String, Integer> chestCategoryCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        CHEST_MEMORY.values().forEach(loc -> counts.merge(loc.category(), 1, Integer::sum));
        return Map.copyOf(counts);
    }

    @Override
    public void cancel() {
        this.chestPos = null;
    }
}
