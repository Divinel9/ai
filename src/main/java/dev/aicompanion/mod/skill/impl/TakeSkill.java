package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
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
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        if (this.chestPos == null) {
            this.chestPos = findChest(companion);
            if (this.chestPos == null) {
                return SkillResult.failed("no_chest_nearby");
            }
        }

        double distSq = companion.squaredDistanceTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.0);
            return SkillResult.running("moving to chest");
        }

        // BlockEntity → Inventory 캐스트
        Inventory containerInventory = toInventory(serverWorld.getBlockEntity(this.chestPos));
        if (containerInventory == null) {
            return SkillResult.failed("cannot_open_chest");
        }

        // InventoryController로 slot-by-slot 추출 + markDirty()
        InventoryController inv = companion.getInventoryController();
        String targetName = this.itemId.contains(":") ? this.itemId.substring(this.itemId.indexOf(':') + 1) : this.itemId;
        boolean took = inv.retrieveMatchingFromInventory(containerInventory, targetName, 0); // 0 = 전부

        companion.swingHand(Hand.MAIN_HAND);

        if (!took) {
            return SkillResult.failed("item_not_found_in_chest: " + this.itemId);
        }
        return SkillResult.success("took " + this.itemId + " from " + chestPos.toShortString());
    }

    private BlockPos findChest(CompanionEntity companion) {
        // perception에서 먼저 확인
        BlockPos perceptionPos = companion.getPerceptionSnapshot().nearestContainerPos().orElse(null);
        if (perceptionPos != null) {
            return perceptionPos;
        }

        // 직접 스캔 (BlockEntity 기반)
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

    // ═══════════════════════════════════════════════════════════════════════
    // Persistent chest location memory — delegates to StoreSkill shared memory
    // (ported from StorageLocationMemory)
    // ═══════════════════════════════════════════════════════════════════════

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
