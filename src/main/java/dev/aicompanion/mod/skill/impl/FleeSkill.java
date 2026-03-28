package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 위험에서 도망치는 스킬.
 * - 플레이어가 있으면 플레이어 뒤쪽으로 숨기 (from FearHideBehavior)
 * - 엄폐물 찾기: 벽 옆 위치 우선 (from FearHideBehavior.findCoverAround)
 * - 없으면 현재 바라보는 방향 반대로 이동
 * - 전투 타겟 해제
 */
public final class FleeSkill implements Skill {
    private static final double FLEE_SPEED = 1.5D;
    private static final double SAFE_DISTANCE_SQ = 400.0D;
    private static final int MAX_FLEE_TICKS = 200;

    private int tickCount;
    private boolean started;
    private BlockPos coverTarget;

    @Override
    public String name() { return "flee"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("flee")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH)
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

        this.tickCount++;
        if (this.tickCount > MAX_FLEE_TICKS) {
            return SkillResult.success("fled for " + MAX_FLEE_TICKS + " ticks");
        }

        companion.setTarget(null);

        ServerPlayerEntity owner = companion.getOwnerPlayer();

        if (owner != null) {
            if (!this.started) {
                this.coverTarget = findCoverBehindOwner(companion, owner);
                this.started = true;
            }

            if (this.coverTarget != null) {
                double distToCover = companion.squaredDistanceTo(
                    this.coverTarget.getX() + 0.5, this.coverTarget.getY(), this.coverTarget.getZ() + 0.5);
                if (distToCover <= 2.25) {
                    companion.getNavigation().stop();
                    companion.getLookControl().lookAt(owner, 20.0F, 20.0F);
                    return SkillResult.running("hiding behind cover", (float) this.tickCount / MAX_FLEE_TICKS);
                }
                companion.getNavigation().startMovingTo(
                    this.coverTarget.getX() + 0.5, this.coverTarget.getY(),
                    this.coverTarget.getZ() + 0.5, FLEE_SPEED);
                return SkillResult.running("fleeing to cover", (float) this.tickCount / MAX_FLEE_TICKS);
            }

            double distSq = companion.squaredDistanceTo(owner);
            if (distSq < SAFE_DISTANCE_SQ && this.started) {
                return SkillResult.success("reached owner safely");
            }
            companion.getNavigation().startMovingTo(owner, FLEE_SPEED);
            return SkillResult.running("fleeing toward owner", (float) this.tickCount / MAX_FLEE_TICKS);
        }

        if (!this.started) {
            Vec3d backward = companion.getRotationVector().multiply(-20.0D);
            Vec3d target = companion.getPos().add(backward);
            companion.getNavigation().startMovingTo(target.x, target.y, target.z, FLEE_SPEED);
            this.started = true;
        }

        if (companion.getNavigation().isIdle() && this.started) {
            return SkillResult.success("fled to safety");
        }

        return SkillResult.running("fleeing from danger", (float) this.tickCount / MAX_FLEE_TICKS);
    }

    @Override
    public void cancel() {
        this.tickCount = 0;
        this.started = false;
        this.coverTarget = null;
    }

    private BlockPos findCoverBehindOwner(CompanionEntity companion, ServerPlayerEntity owner) {
        BlockPos ownerPos = owner.getBlockPos();
        int offsetX = -owner.getHorizontalFacing().getOffsetX();
        int offsetZ = -owner.getHorizontalFacing().getOffsetZ();
        BlockPos preferred = ownerPos.add((int) Math.round(offsetX * 2.0), 0, (int) Math.round(offsetZ * 2.0));

        World world = companion.getWorld();
        for (int radius = 0; radius <= 3; radius++) {
            for (BlockPos candidate : BlockPos.iterateOutwards(preferred, radius, 1, radius)) {
                if (!hasHeadroom(world, candidate) || !hasSupport(world, candidate)) continue;
                if (solidNeighborCount(world, candidate) <= 0) continue;
                if (ownerPos.getSquaredDistance(candidate) > 36.0D) continue;
                return candidate.toImmutable();
            }
        }

        if (hasHeadroom(world, preferred) && hasSupport(world, preferred)) {
            return preferred.toImmutable();
        }
        return null;
    }

    private static boolean hasHeadroom(World world, BlockPos pos) {
        return !world.getBlockState(pos).blocksMovement() && !world.getBlockState(pos.up()).blocksMovement();
    }

    private static boolean hasSupport(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).blocksMovement();
    }

    private static int solidNeighborCount(World world, BlockPos pos) {
        int count = 0;
        for (BlockPos neighbor : new BlockPos[]{pos.north(), pos.south(), pos.east(), pos.west()}) {
            if (world.getBlockState(neighbor).blocksMovement()) count++;
        }
        return count;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Home base evacuation (ported from AutoEvacuation)
    // ═══════════════════════════════════════════════════════════════════════

    private static final double EVAC_HP_THRESHOLD = 0.15;
    private static final int EVAC_MOB_COUNT_THRESHOLD = 5;
    private static BlockPos homeBase;

    /** Check if evacuation is warranted based on HP ratio and mob count. */
    public static boolean shouldEvacuate(double hpRatio, int mobCount) {
        return hpRatio <= EVAC_HP_THRESHOLD || mobCount >= EVAC_MOB_COUNT_THRESHOLD;
    }

    /** Set the home base position for evacuation. */
    public static void setHomeBase(BlockPos home) {
        homeBase = home == null ? null : home.toImmutable();
    }

    /** Get the evacuation target (home base if set). */
    public static java.util.Optional<BlockPos> getEvacuationTarget() {
        return homeBase == null ? java.util.Optional.empty() : java.util.Optional.of(homeBase.toImmutable());
    }
}
