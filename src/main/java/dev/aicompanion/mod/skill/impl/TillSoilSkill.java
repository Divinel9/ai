package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * 흙/잔디 블록을 농지(farmland)로 변환하는 스킬.
 * - DIRT, GRASS_BLOCK → FARMLAND
 * - pos.up()이 공기인 경우에만 변환
 * - 컴패니언 위치 기준 반경 스캔
 */
public final class TillSoilSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SCAN_RADIUS = 8;

    private int tilled;
    private BlockPos currentTarget;

    @Override
    public String name() { return "till_soil"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("till_soil")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        if (this.currentTarget == null) {
            this.currentTarget = findTillableBlock(companion, serverWorld);
            if (this.currentTarget == null) {
                return this.tilled > 0
                    ? SkillResult.success("tilled " + this.tilled + " blocks into farmland")
                    : SkillResult.failed(FailureCode.TARGET_GONE, "no_tillable_soil", true);
            }
        }

        double distSq = companion.squaredDistanceTo(
            currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5, 1.0);
            return SkillResult.running("moving to soil " + this.tilled, Math.max(0.01f, Math.min(0.99f, (float) this.tilled * 0.1f)));
        }

        BlockState state = serverWorld.getBlockState(this.currentTarget);
        if (!isTillable(state) || !serverWorld.getBlockState(this.currentTarget.up()).isAir()) {
            this.currentTarget = null;
            return SkillResult.running("target invalid, finding next", Math.max(0.01f, Math.min(0.99f, (float) this.tilled * 0.1f)));
        }

        equipHoe(companion);
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockState(this.currentTarget, Blocks.FARMLAND.getDefaultState());
        this.tilled++;
        this.currentTarget = null;

        return SkillResult.running("tilling " + this.tilled, Math.max(0.01f, Math.min(0.99f, (float) this.tilled * 0.1f)));
    }

    @Override
    public void cancel() {
        this.tilled = 0;
        this.currentTarget = null;
    }

    private BlockPos findTillableBlock(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (isTillable(state) && world.getBlockState(pos.up()).isAir()) {
                        double dist = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        if (dist < nearestDist) {
                            nearestDist = dist;
                            nearest = pos.toImmutable();
                        }
                    }
                }
            }
        }
        return nearest;
    }

    /**
     * Equip a hoe from inventory to main hand, if not already holding one.
     */
    private void equipHoe(CompanionEntity companion) {
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && mainHand.getItem() instanceof HoeItem) {
            return; // already holding a hoe
        }

        var inventory = companion.getCompanionInventory();
        if (inventory == null) return;

        int bestSlot = -1;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof HoeItem) {
                bestSlot = slot;
                break;
            }
        }

        if (bestSlot < 0) return; // no hoe found, till with bare hands

        // Stash current hand item back to inventory
        if (!mainHand.isEmpty()) {
            var invCtrl = companion.getInventoryController();
            if (invCtrl != null) {
                invCtrl.returnStack(mainHand.copy());
            }
        }

        // Equip the hoe
        ItemStack hoeStack = inventory.getStack(bestSlot).copy();
        inventory.setStack(bestSlot, ItemStack.EMPTY);
        companion.equipStack(EquipmentSlot.MAINHAND, hoeStack);
    }

    private boolean isTillable(BlockState state) {
        return state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Water proximity validation (ported from FarmingIrrigationChecker & WaterFlowDetector)
    // ═══════════════════════════════════════════════════════════════════════

    /** Maximum water range for farmland hydration (vanilla: 4 blocks horizontal). */
    private static final int WATER_RANGE = 4;

    /**
     * Check if a farmland position is irrigated (has water within 4 blocks horizontally, 1 block vertically).
     * Ported from FarmingIrrigationChecker.isIrrigated.
     */
    public static boolean isIrrigated(BlockPos farmland, ServerWorld world) {
        if (farmland == null || world == null) return false;
        for (int dx = -WATER_RANGE; dx <= WATER_RANGE; dx++) {
            for (int dz = -WATER_RANGE; dz <= WATER_RANGE; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos check = farmland.add(dx, dy, dz);
                    if (world.getBlockState(check).isOf(Blocks.WATER)) return true;
                }
            }
        }
        return false;
    }

    /**
     * Count how many blocks in the scan area have nearby water (hydration check).
     * Returns the percentage of irrigated tillable blocks (0.0 to 1.0).
     */
    public static double checkAreaHydration(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) return 0.0;
        int total = 0;
        int irrigated = 0;
        int safeRadius = Math.max(1, Math.min(radius, 16));
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.FARMLAND)) {
                        total++;
                        if (isIrrigated(pos, world)) irrigated++;
                    }
                }
            }
        }
        return total == 0 ? 0.0 : (double) irrigated / total;
    }

    /**
     * Detect if water at a position is flowing (has an adjacent air block horizontally).
     * Ported from WaterFlowDetector.
     */
    public static boolean isWaterFlowing(ServerWorld world, BlockPos waterPos) {
        if (world == null || waterPos == null) return false;
        BlockState state = world.getBlockState(waterPos);
        if (!state.isOf(Blocks.WATER)) return false;
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(waterPos.offset(direction)).isAir()) return true;
        }
        return false;
    }

    /**
     * Calculate how many additional water source blocks are needed to irrigate the area.
     * Returns the number of dry (un-irrigated) farmland blocks found.
     */
    public static int countDryFarmland(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) return 0;
        int dry = 0;
        int safeRadius = Math.max(1, Math.min(radius, 16));
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                BlockPos pos = center.add(dx, 0, dz);
                if (world.getBlockState(pos).isOf(Blocks.FARMLAND) && !isIrrigated(pos, world)) {
                    dry++;
                }
            }
        }
        return dry;
    }
}
