package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class StuckRecoveryController {
    private static final double OFFSET_RECOVERY_ARRIVAL_DISTANCE_SQ = 2.25D;
    private static final double FAR_OWNER_DISTANCE_SQ = 576.0D;
    private static final double REROUTE_SPEED_BOOST = 1.16D;
    private Vec3d lastPos = Vec3d.ZERO;
    private int stationaryTicks;

    public void tick(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.isInFirstContactSequence()) {
            this.reset(companion.getPos());
            return;
        }
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.FOLLOW_PLAYER) {
            companion.getNavigation().stop();
            this.reset(companion.getPos());
            return;
        }

        Optional<BlockPos> followTarget = desiredFollowTarget(companion, owner);
        double desiredDistance = CompanionFollowOwnerGoal.effectiveFollowDistance(companion, false);
        double distanceSq = followTarget.isPresent()
            ? squaredDistanceTo(companion, followTarget.get())
            : companion.squaredDistanceTo(owner);
        if (distanceSq <= (followTarget.isPresent() ? OFFSET_RECOVERY_ARRIVAL_DISTANCE_SQ : desiredDistance * desiredDistance)) {
            this.reset(companion.getPos());
            return;
        }

        if (companion.getPos().squaredDistanceTo(this.lastPos) < 0.01D) {
            this.stationaryTicks++;
        } else {
            this.stationaryTicks = 0;
            this.lastPos = companion.getPos();
        }

        if (this.stationaryTicks == 20) {
            startMovingToRecoveryTarget(companion, owner, followTarget, 1.08D);
            companion.getBehaviorSettings().setLastWorkCycleSummary(summaryCodeForTest(this.stationaryTicks, false));
        } else if (this.stationaryTicks == 35) {
            companion.jump();
            startMovingToRecoveryTarget(companion, owner, followTarget, 1.12D);
            companion.getBehaviorSettings().setLastWorkCycleSummary(summaryCodeForTest(this.stationaryTicks, false));
        } else if (this.stationaryTicks == 50) {
            if (breakRecoveryObstacle(companion, owner, followTarget)) {
                startMovingToRecoveryTarget(companion, owner, followTarget, REROUTE_SPEED_BOOST);
                companion.getBehaviorSettings().setLastWorkCycleSummary("follow_recovery:break_obstacle:stationary=" + this.stationaryTicks);
                this.reset(companion.getPos());
                return;
            }
            startMovingToRecoveryTarget(companion, owner, followTarget, REROUTE_SPEED_BOOST);
            companion.getBehaviorSettings().setLastWorkCycleSummary("follow_recovery:reroute:stationary=" + this.stationaryTicks);
        } else if (this.stationaryTicks > 80 || companion.squaredDistanceTo(owner) > FAR_OWNER_DISTANCE_SQ) {
            if (shouldAttemptEmergencyTeleport(distanceSq) && emergencyTeleportToRecoveryTarget(companion, owner, followTarget)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(summaryCodeForTest(this.stationaryTicks, true));
                this.reset(companion.getPos());
                return;
            }
            boolean rerouted = startRerouteSweep(companion, owner, followTarget);
            if (rerouted) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("follow_recovery:reroute:stationary=" + this.stationaryTicks);
            }
            this.reset(companion.getPos());
        }
    }

    static String summaryCodeForTest(int stationaryTicks, boolean teleported) {
        if (teleported) {
            return "follow_recovery:teleport:stationary=" + stationaryTicks;
        }
        if (stationaryTicks >= 35) {
            return "follow_recovery:jump:stationary=" + stationaryTicks;
        }
        return "follow_recovery:move:stationary=" + stationaryTicks;
    }

    private boolean shouldAttemptEmergencyTeleport(double distanceSq) {
        return distanceSq >= FAR_OWNER_DISTANCE_SQ
            || CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(distanceSq, this.stationaryTicks);
    }

    private void startMovingToRecoveryTarget(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        Optional<BlockPos> followTarget,
        double baseSpeed
    ) {
        double speed = baseSpeed * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion);
        if (followTarget.isPresent()) {
            BlockPos target = followTarget.get();
            companion.getCompanionBrain().getPathfindingEngine().start(companion, target, speed, "follow_recovery");
            return;
        }
        companion.getCompanionBrain().getPathfindingEngine().start(companion, owner.getBlockPos(), speed, "follow_owner");
    }

    private boolean startRerouteSweep(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        Optional<BlockPos> followTarget
    ) {
        BlockPos center = followTarget.orElse(owner.getBlockPos());
        double speed = REROUTE_SPEED_BOOST * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion);
        for (BlockPos candidate : BlockPos.iterate(center.add(-3, -1, -3), center.add(3, 1, 3))) {
            if (!isRecoveryCandidate(companion, candidate)) {
                continue;
            }
            if (companion.getCompanionBrain().getPathfindingEngine().start(companion, candidate.toImmutable(), speed, "follow_reroute")) {
                return true;
            }
        }
        return companion.getCompanionBrain().getPathfindingEngine().start(companion, owner.getBlockPos(), speed, "follow_owner");
    }

    private boolean emergencyTeleportToRecoveryTarget(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        Optional<BlockPos> followTarget
    ) {
        BlockPos target = findEmergencyTeleportTarget(companion, owner, followTarget);
        if (target == null) {
            return false;
        }
        companion.getNavigation().stop();
        companion.refreshPositionAndAngles(
            target.getX() + 0.5D,
            target.getY(),
            target.getZ() + 0.5D,
            companion.getYaw(),
            companion.getPitch()
        );
        startMovingToRecoveryTarget(companion, owner, followTarget, REROUTE_SPEED_BOOST);
        return true;
    }

    private BlockPos findEmergencyTeleportTarget(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        Optional<BlockPos> followTarget
    ) {
        List<BlockPos> candidates = new ArrayList<>();
        followTarget.ifPresent(target -> candidates.add(target.toImmutable()));
        BlockPos ownerPos = owner.getBlockPos();
        candidates.add(ownerPos.up().toImmutable());
        for (BlockPos candidate : BlockPos.iterate(ownerPos.add(-1, 0, -1), ownerPos.add(1, 1, 1))) {
            candidates.add(candidate.toImmutable());
        }
        for (BlockPos candidate : candidates) {
            if (isRecoveryCandidate(companion, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean breakRecoveryObstacle(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        Optional<BlockPos> followTarget
    ) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        BlockPos target = followTarget.orElse(owner.getBlockPos());
        Vec3d offset = new Vec3d(target.getX() + 0.5D - companion.getX(), 0.0D, target.getZ() + 0.5D - companion.getZ());
        if (offset.lengthSquared() < 0.25D) {
            return false;
        }
        Vec3d normalized = offset.normalize();
        BlockPos feetPos = BlockPos.ofFloored(
            companion.getX() + (normalized.x * 0.9D),
            companion.getY(),
            companion.getZ() + (normalized.z * 0.9D)
        );
        if (tryBreakObstacleBlock(companion, serverWorld, feetPos)) {
            return true;
        }
        return tryBreakObstacleBlock(companion, serverWorld, feetPos.up());
    }

    private boolean tryBreakObstacleBlock(CompanionEntity companion, ServerWorld serverWorld, BlockPos pos) {
        if (pos == null) {
            return false;
        }
        BlockState state = serverWorld.getBlockState(pos);
        if (state.isAir()
            || !state.blocksMovement()
            || !state.getFluidState().isEmpty()
            || state.isOf(Blocks.BEDROCK)) {
            return false;
        }
        companion.setCurrentHand(Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        return serverWorld.breakBlock(pos, false, companion);
    }

    private boolean isRecoveryCandidate(CompanionEntity companion, BlockPos candidate) {
        BlockState feet = companion.getWorld().getBlockState(candidate);
        BlockState head = companion.getWorld().getBlockState(candidate.up());
        BlockState ground = companion.getWorld().getBlockState(candidate.down());
        return !feet.blocksMovement()
            && !head.blocksMovement()
            && ground.blocksMovement();
    }

    private Optional<BlockPos> desiredFollowTarget(CompanionEntity companion, ServerPlayerEntity owner) {
        return CompanionFollowOwnerGoal.resolveFollowTarget(companion, owner.getBlockPos(), owner.getHorizontalFacing(), false);
    }

    private static double squaredDistanceTo(CompanionEntity companion, BlockPos target) {
        return companion.squaredDistanceTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
    }

    private void reset(Vec3d pos) {
        this.lastPos = pos;
        this.stationaryTicks = 0;
    }
}
