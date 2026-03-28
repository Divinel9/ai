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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class TakeSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SCAN_RADIUS = 16;

    private final String itemId;
    private BlockPos chestPos;

    public TakeSkill(String itemId) {
        this.itemId = itemId == null ? "" : itemId;
    }

    @Override
    public String name() { return "take"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("take")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.TARGET_GONE, FailureCode.NO_ITEM)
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

        // Resolve item from ctx.args if present
        String resolvedItem = this.itemId;
        int resolvedCount = 0; // 0 = take all
        JsonObject args = ctx.args();
        if (args != null) {
            if (args.has("item")) resolvedItem = args.get("item").getAsString();
            if (args.has("count")) resolvedCount = Math.max(0, args.get("count").getAsInt());
        }
        if (resolvedItem == null) resolvedItem = "";
        String targetName = resolvedItem.contains(":") ? resolvedItem.substring(resolvedItem.indexOf(':') + 1) : resolvedItem;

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
                return SkillResult.failed(FailureCode.TARGET_GONE, "no_chest_nearby", true);
            }
        }

        double distSq = companion.squaredDistanceTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.0);
            companion.getLookControl().lookAt(chestPos.getX() + 0.5, chestPos.getY() + 0.5, chestPos.getZ() + 0.5);
            return SkillResult.running("moving to chest", 0.3f);
        }

        // Interact with block (ManipulationEngine animation + validation)
        ManipulationEngine takeEngine = getManipulationEngine(companion);
        if (takeEngine != null) {
            takeEngine.interactWithBlock(companion, serverWorld, this.chestPos);
        }

        // BlockEntity -> Inventory cast
        Inventory containerInventory = toInventory(serverWorld.getBlockEntity(this.chestPos));
        if (containerInventory == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "cannot_open_chest", true);
        }

        // InventoryController: slot-by-slot extraction + markDirty()
        InventoryController inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }

        // Pre-check: is companion inventory full?
        if (inv.estimatedFreeCapacity() <= 0) {
            return SkillResult.failed(FailureCode.INVENTORY_FULL, "inventory_full", true);
        }

        // Pre-check: does the chest actually contain the requested item?
        if (!targetName.isEmpty() && !containerHasItem(containerInventory, targetName)) {
            return SkillResult.failed(FailureCode.NO_ITEM, "item_not_found_in_chest: " + resolvedItem, true);
        }

        // Snapshot inventory state before transfer for verification
        int invCountBefore = inv.totalItemCount();

        boolean took = inv.retrieveMatchingFromInventory(containerInventory, targetName, resolvedCount);

        companion.swingHand(Hand.MAIN_HAND);

        if (!took) {
            return SkillResult.failed(FailureCode.NO_ITEM, "item_not_found_in_chest: " + resolvedItem, true);
        }

        // Post-transfer verification: confirm items actually entered the inventory
        int invCountAfter = inv.totalItemCount();
        if (invCountAfter <= invCountBefore) {
            return SkillResult.failed(FailureCode.VERIFICATION_FAILED, "take_verification_failed", true);
        }

        // Remember chest category after taking
        String category = resolvedItem.isEmpty() ? "general" : StoreSkill.categorizeItem(resolvedItem);
        rememberChest(this.chestPos, category, serverWorld.getTime());

        return SkillResult.success("took " + (resolvedItem.isEmpty() ? "items" : resolvedItem) + " from " + chestPos.toShortString());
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
        return findChestContaining(companion, this.itemId);
    }

    /**
     * Find a chest containing the requested item.
     * Searches: 1) remembered chests by category, 2) perception, 3) direct scan.
     * Prefers chests that actually contain the target item.
     */
    private BlockPos findChestContaining(CompanionEntity companion, String targetItem) {
        // 1) Search all known chests for the target item
        if (targetItem != null && !targetItem.isEmpty()) {
            String category = StoreSkill.categorizeItem(targetItem);
            // Check remembered chests in this category
            java.util.Optional<BlockPos> remembered = findChestByCategory(category, companion.getBlockPos());
            if (remembered.isPresent()) {
                BlockEntity be = companion.getWorld().getBlockEntity(remembered.get());
                Inventory inv = toInventory(be);
                if (inv != null && containerHasItem(inv, targetItem)) {
                    return remembered.get();
                }
            }
            // Also check all known chests regardless of category
            for (BlockPos knownPos : StoreSkill.allKnownChests()) {
                BlockEntity be = companion.getWorld().getBlockEntity(knownPos);
                Inventory inv = toInventory(be);
                if (inv != null && containerHasItem(inv, targetItem)) {
                    return knownPos;
                }
            }
        }

        // 2) perception
        BlockPos perceptionPos = companion.getPerceptionSnapshot().nearestContainerPos().orElse(null);
        if (perceptionPos != null) {
            return perceptionPos;
        }

        // 3) Direct scan — prefer chests with target item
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
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = pos.toImmutable();
            }
            if (targetItem != null && !targetItem.isEmpty() && dist < bestMatchDist) {
                if (containerHasItem(inv, targetItem)) {
                    bestMatchDist = dist;
                    bestMatch = pos.toImmutable();
                }
            }
        }
        return bestMatch != null ? bestMatch : nearest;
    }

    /** Check if a container inventory has the given item. */
    private static boolean containerHasItem(Inventory inv, String targetItem) {
        if (targetItem == null || targetItem.isEmpty()) return true;
        String search = targetItem.contains(":") ? targetItem.substring(targetItem.indexOf(':') + 1) : targetItem;
        for (int slot = 0; slot < inv.size(); slot++) {
            net.minecraft.item.ItemStack stack = inv.getStack(slot);
            if (!stack.isEmpty()) {
                String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                if (itemId.contains(search) || search.contains(itemId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Inventory toInventory(BlockEntity blockEntity) {
        if (blockEntity instanceof ChestBlockEntity chest) return chest;
        if (blockEntity instanceof BarrelBlockEntity barrel) return barrel;
        return null;
    }

    // ================================================================
    // Persistent chest location memory -- delegates to StoreSkill shared memory
    // ================================================================

    /**
     * Remember a chest location. Delegates to StoreSkill.rememberChest.
     */
    public static void rememberChest(BlockPos pos, String category, long currentTick) {
        StoreSkill.rememberChest(pos, category, currentTick);
    }

    /**
     * Find a remembered chest by category. Delegates to StoreSkill.findChestByCategory.
     */
    public static java.util.Optional<BlockPos> findChestByCategory(String category, BlockPos nearPos) {
        return StoreSkill.findChestByCategory(category, nearPos);
    }

    @Override
    public void cancel() {
        this.chestPos = null;
    }
}
