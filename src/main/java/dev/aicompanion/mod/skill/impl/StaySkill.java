package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.ai.CompanionBrainV2;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 정지 스킬.
 * - 기본: 현재 위치에서 정지
 * - 계단/캠프파이어 근처면 앉기 (from SitBehavior)
 * - 앉은 후 주인 바라보기
 */
public final class StaySkill implements Skill {
    private static final int SIT_SEARCH_RANGE = 4;
    private static final double APPROACH_SPEED = 0.8D;

    private BlockPos seatTarget;
    private boolean seated;
    private int tickCount;

    @Override
    public String name() { return "stay"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("stay")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(Integer.MAX_VALUE)
            .interruptPolicy(InterruptPolicy.SAFE_CANCEL)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        this.tickCount++;

        // Continuously suppress autonomous behavior tree while stay is active
        try {
            var brain = companion.getBrainV2();
            if (brain != null) {
                brain.runtimeBlackboard().suppressBehaviorTree(
                        companion.getWorld().getTime() + 100);
            }
        } catch (Exception e) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[StaySkill] Failed to suppress behavior tree", e);
        }

        // First tick: immediately stop all movement, then look for a seat
        if (this.tickCount == 1) {
            companion.getNavigation().stop();
            companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
            if (!this.seated) {
                this.seatTarget = findSeatBlock(companion);
            }
        }

        // If we found a seat, approach it (do NOT stop navigation during approach)
        if (this.seatTarget != null && !this.seated) {
            double distance = Math.sqrt(companion.getBlockPos().getSquaredDistance(this.seatTarget));
            if (distance > 1.5D) {
                companion.getNavigation().startMovingTo(
                    this.seatTarget.getX() + 0.5D, this.seatTarget.getY(),
                    this.seatTarget.getZ() + 0.5D, APPROACH_SPEED);
                // Oscillating progress to avoid stall detection
                float progress = 0.3f + 0.05f * (this.tickCount % 10);
                return SkillResult.running("approaching seat", progress);
            }
            // Arrived at seat - sit down
            this.seated = true;
            companion.getNavigation().stop();
            companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        } else {
            // Only stop navigation when NOT approaching a seat
            companion.getNavigation().stop();
        }

        // Look at owner while staying
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            companion.getLookControl().lookAt(owner, 18.0F, 18.0F);
        }

        // Oscillating progress to prevent stall detection (stay is a persistent skill)
        float progress = 0.5f + 0.05f * (this.tickCount % 10);
        return SkillResult.running(this.seated ? "sitting" : "staying", progress);
    }

    @Override
    public void cancel() {
        this.seatTarget = null;
        this.seated = false;
        this.tickCount = 0;
    }

    /**
     * Keep behavior tree suppressed for 5 seconds ahead while stay is active.
     * This prevents autonomous idle behaviors from overriding the player's stay command.
     */
    private void suppressBehaviorTreeWhileActive(CompanionEntity companion) {
        CompanionBrainV2 brain = companion.getBrainV2();
        if (brain == null) return;
        RuntimeBlackboard bb = brain.runtimeBlackboard();
        if (bb == null) return;
        long currentTick = companion.getWorld().getTime();
        // Extend suppression 100 ticks (5 sec) into the future each tick
        bb.suppressBehaviorTree(currentTick + 100);
    }

    /**
     * Find a stairs or campfire block to sit on (from SitBehavior).
     */
    private BlockPos findSeatBlock(CompanionEntity companion) {
        World world = companion.getWorld();
        if (world == null) return null;

        BlockPos center = companion.getBlockPos();
        for (BlockPos candidate : BlockPos.iterateOutwards(center, SIT_SEARCH_RANGE, 1, SIT_SEARCH_RANGE)) {
            BlockState state = world.getBlockState(candidate);
            if (!(state.getBlock() instanceof StairsBlock) && !(state.getBlock() instanceof CampfireBlock)) {
                continue;
            }
            // Check standing spots around the seat block
            for (BlockPos standPos : standingSpots(candidate)) {
                if (center.getSquaredDistance(standPos) > SIT_SEARCH_RANGE * SIT_SEARCH_RANGE) continue;
                if (canStandAt(world, standPos)) {
                    return standPos.toImmutable();
                }
            }
        }
        return null;
    }

    private static boolean canStandAt(World world, BlockPos pos) {
        return !world.getBlockState(pos).blocksMovement()
            && !world.getBlockState(pos.up()).blocksMovement()
            && world.getBlockState(pos.down()).blocksMovement();
    }

    private static BlockPos[] standingSpots(BlockPos source) {
        return new BlockPos[] {
            source.up(), source.north(), source.south(), source.east(), source.west()
        };
    }
}
