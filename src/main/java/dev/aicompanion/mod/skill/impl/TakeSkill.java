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
            return SkillResult.failed("not_server_world");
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
                return SkillResult.failed("no_chest_nearby");
            }
        }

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

        // InventoryController: slot-by-slot extraction + markDirty()
        InventoryController inv = companion.getInventoryController();
        boolean took = inv.retrieveMatchingFromInventory(containerInventory, targetName, resolvedCount);

        companion.swingHand(Hand.MAIN_HAND);

        if (!took) {
            return SkillResult.failed("item_not_found_in_chest: " + resolvedItem);
        }
        return SkillResult.success("took " + (resolvedItem.isEmpty() ? "items" : resolvedItem) + " from " + chestPos.toShortString());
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
}
