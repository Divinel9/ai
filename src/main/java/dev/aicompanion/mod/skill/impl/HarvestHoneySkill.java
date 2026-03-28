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
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * 벌통에서 꿀을 수확하는 스킬.
 * - BEEHIVE / BEE_NEST 탐색
 * - honey_level이 5(가득 참)인지 확인
 * - 아래에 캠프파이어가 있는지 확인 (벌 분노 방지)
 * - 유리병 → 꿀 병, 가위 → 벌집 조각
 */
public final class HarvestHoneySkill implements Skill {
    private static final double REACH_SQ = 9.0D;
    private static final int SCAN_RADIUS = 8;
    private static final int FULL_HONEY_LEVEL = 5;

    private static final int SEARCH_TIMEOUT_TICKS = 40;
    private BlockPos hiveTarget;
    private boolean harvested;
    private int searchTicks;

    @Override
    public String name() { return "harvest_honey"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("harvest_honey")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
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

        if (this.harvested) {
            return SkillResult.success("honey harvested");
        }

        if (this.hiveTarget == null) {
            this.hiveTarget = findReadyBeehive(companion, serverWorld);
            if (this.hiveTarget == null) {
                this.searchTicks++;
                if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                    return SkillResult.failed(FailureCode.TARGET_GONE, "no_ready_beehive", true);
                }
                return SkillResult.running("searching for ready beehive", (float) this.searchTicks / SEARCH_TIMEOUT_TICKS * 0.3f);
            }
            this.searchTicks = 0;
        }

        double distSq = companion.squaredDistanceTo(
            hiveTarget.getX() + 0.5, hiveTarget.getY(), hiveTarget.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                hiveTarget.getX() + 0.5, hiveTarget.getY(), hiveTarget.getZ() + 0.5, 1.0);
            return SkillResult.running("approaching beehive", 0.3f);
        }

        BlockState state = serverWorld.getBlockState(this.hiveTarget);
        if (!isReadyHive(state)) {
            this.hiveTarget = null;
            return SkillResult.running("hive not ready, searching again", 0.1f);
        }

        // Check campfire below for safety
        boolean campfireBelow = hasCampfireBelow(serverWorld, this.hiveTarget);

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
        }

        // Try glass bottle first (honey bottle), then shears (honeycomb)
        companion.swingHand(Hand.MAIN_HAND);
        String product;

        if (inv.countMatchingTarget("glass_bottle") > 0) {
            inv.extractMatchingStacks("glass_bottle", 1);
            inv.add(new ItemStack(Items.HONEY_BOTTLE));
            product = "honey_bottle";
        } else if (inv.countMatchingTarget("shears") > 0) {
            inv.add(new ItemStack(Items.HONEYCOMB, 3));
            product = "honeycomb x3";
        } else {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_bottle_or_shears", true);
        }

        // Reset honey level
        if (state.contains(BeehiveBlock.HONEY_LEVEL)) {
            serverWorld.setBlockState(this.hiveTarget, state.with(BeehiveBlock.HONEY_LEVEL, 0));
        }

        this.harvested = true;
        return SkillResult.success("harvested " + product + (campfireBelow ? "" : " (warning: no campfire)"));
    }

    @Override
    public void cancel() {
        this.hiveTarget = null;
        this.harvested = false;
        this.searchTicks = 0;
    }

    private BlockPos findReadyBeehive(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SCAN_RADIUS, -2, -SCAN_RADIUS),
                center.add(SCAN_RADIUS, 4, SCAN_RADIUS))) {
            BlockState state = world.getBlockState(pos);
            if (isReadyHive(state)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private boolean isReadyHive(BlockState state) {
        if (!state.isOf(Blocks.BEEHIVE) && !state.isOf(Blocks.BEE_NEST)) return false;
        return state.contains(BeehiveBlock.HONEY_LEVEL)
            && state.get(BeehiveBlock.HONEY_LEVEL) >= FULL_HONEY_LEVEL;
    }

    private boolean hasCampfireBelow(ServerWorld world, BlockPos hivePos) {
        for (int dy = 1; dy <= 5; dy++) {
            BlockState below = world.getBlockState(hivePos.down(dy));
            if (below.isOf(Blocks.CAMPFIRE) || below.isOf(Blocks.SOUL_CAMPFIRE)) {
                return true;
            }
            if (!below.isAir()) break;
        }
        return false;
    }
}
