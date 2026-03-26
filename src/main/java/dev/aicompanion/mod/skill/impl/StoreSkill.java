package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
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
            return SkillResult.failed("not_server_world");
        }

        // Resolve item filter and target pos from ctx
        String itemFilter = "";
        int itemCount = 0;
        JsonObject args = ctx.args();
        if (args != null) {
            if (args.has("item")) itemFilter = args.get("item").getAsString();
            if (args.has("count")) itemCount = args.get("count").getAsInt();
        }

        // Resolve chest position from ctx.targetPos or scan
        if (this.chestPos == null) {
            if (ctx.hasTargetPos()) {
                BlockEntity be = serverWorld.getBlockEntity(ctx.targetPos());
                if (toInventory(be) != null) {
                    this.chestPos = ctx.targetPos().toImmutable();
                }
            }
            if (this.chestPos == null) {
                this.chestPos = findChest(companion);
            }
            if (this.chestPos == null) {
                return SkillResult.failed("no_chest_nearby");
            }
        }

        // Navigate to chest
        double distSq = companion.squaredDistanceTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.0);
            companion.getLookControl().lookAt(chestPos.getX() + 0.5, chestPos.getY() + 0.5, chestPos.getZ() + 0.5);
            return SkillResult.running("moving to chest");
        }

        // BlockEntity -> Inventory cast
        Inventory containerInventory = toInventory(serverWorld.getBlockEntity(this.chestPos));
        if (containerInventory == null) {
            return SkillResult.failed("cannot_open_chest");
        }

        // Move hand items to inventory first so they can be stored
        InventoryController inv = companion.getInventoryController();
        moveHandItemsToInventory(companion, inv);

        // InventoryController: slot-by-slot transfer + markDirty()
        boolean stored = inv.storeMatchingInInventory(containerInventory, itemFilter, itemCount);

        companion.swingHand(Hand.MAIN_HAND);

        if (!stored) {
            return SkillResult.failed("nothing_to_store_or_chest_full");
        }

        // Remember this chest location
        rememberChest(this.chestPos, itemFilter.isEmpty() ? "general" : itemFilter, serverWorld.getTime());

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

    private BlockPos findChest(CompanionEntity companion) {
        // perception first
        BlockPos perceptionPos = companion.getPerceptionSnapshot().nearestContainerPos().orElse(null);
        if (perceptionPos != null) {
            return perceptionPos;
        }

        // Direct scan (BlockEntity-based)
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(
            center.add(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS),
            center.add(SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS)
        )) {
            BlockEntity be = companion.getWorld().getBlockEntity(pos);
            if (!(be instanceof ChestBlockEntity) && !(be instanceof BarrelBlockEntity)) {
                continue;
            }
            double dist = center.getSquaredDistance(pos);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = pos.toImmutable();
            }
        }
        return nearest;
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

    /** Shared remembered chest locations. */
    private static final Map<BlockPos, ChestMemoryEntry> rememberedChests = new LinkedHashMap<>();

    private record ChestMemoryEntry(BlockPos pos, String category, long lastAccessTick) {}

    /**
     * Remember a chest location with a category (e.g. "ore", "food", "general").
     */
    public static void rememberChest(BlockPos pos, String category, long currentTick) {
        if (pos == null || category == null || category.isBlank()) return;
        rememberedChests.put(pos.toImmutable(), new ChestMemoryEntry(pos.toImmutable(), category, currentTick));
        while (rememberedChests.size() > MAX_STORED_LOCATIONS) {
            BlockPos oldest = rememberedChests.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().lastAccessTick()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest == null) break;
            rememberedChests.remove(oldest);
        }
    }

    /**
     * Find a remembered chest by category, preferring the nearest one.
     */
    public static Optional<BlockPos> findChestByCategory(String category, BlockPos nearPos) {
        if (category == null || category.isBlank()) return Optional.empty();
        return rememberedChests.values().stream()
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
        return rememberedChests.values().stream()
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
        rememberedChests.values().forEach(loc -> counts.merge(loc.category(), 1, Integer::sum));
        return Map.copyOf(counts);
    }
}
