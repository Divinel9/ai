package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.behavior.CompanionDirective;
import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class CompanionFollowOwnerGoal extends Goal {
    private final CompanionEntity companion;
    private static final double REPATH_DISTANCE_SQ = 9.0D;
    private static final double EMERGENCY_TELEPORT_DISTANCE_SQ = 196.0D;
    private final double speed;
    private ServerPlayerEntity owner;
    private int updateCountdownTicks;
    private int failedPathTicks;

    public CompanionFollowOwnerGoal(CompanionEntity companion, double speed) {
        this.companion = companion;
        this.speed = speed;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (this.companion.isInFirstContactSequence()) {
            return false;
        }
        if (this.companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.FOLLOW_PLAYER) {
            return false;
        }

        this.owner = this.companion.getOwnerPlayer();
        if (this.owner == null || this.owner.isSpectator()) {
            return false;
        }

        return this.companion.squaredDistanceTo(this.owner) > square(this.companion.getDesiredFollowDistance());
    }

    @Override
    public boolean shouldContinue() {
        return this.owner != null
            && this.companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.FOLLOW_PLAYER
            && !this.companion.getNavigation().isIdle()
            && this.companion.squaredDistanceTo(this.owner) > square(Math.max(1.5D, this.companion.getDesiredFollowDistance() - 1.0D));
    }

    @Override
    public void start() {
        this.updateCountdownTicks = 0;
        this.failedPathTicks = 0;
    }

    @Override
    public void stop() {
        this.owner = null;
        this.failedPathTicks = 0;
        this.companion.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.owner == null) {
            return;
        }

        this.companion.getLookControl().lookAt(this.owner, 20.0F, (float) this.companion.getMaxLookPitchChange());
        double distanceSq = this.companion.squaredDistanceTo(this.owner);
        if (shouldAttemptEmergencyTeleport(distanceSq, this.failedPathTicks)) {
            if (teleportNearOwner(this.owner)) {
                this.failedPathTicks = 0;
                this.updateCountdownTicks = 10;
                return;
            }
        }

        if (--this.updateCountdownTicks > 0 && !this.companion.getNavigation().isIdle()) {
            return;
        }

        this.updateCountdownTicks = distanceSq > REPATH_DISTANCE_SQ ? 5 : 10;
        boolean started = this.companion.getNavigation().startMovingTo(this.owner, this.speed);
        if (started) {
            this.failedPathTicks = 0;
            return;
        }

        this.failedPathTicks += this.updateCountdownTicks;
        if (distanceSq >= EMERGENCY_TELEPORT_DISTANCE_SQ) {
            teleportNearOwner(this.owner);
            this.failedPathTicks = 0;
        }
    }

    static boolean shouldAttemptEmergencyTeleport(double distanceSq, int failedPathTicks) {
        return distanceSq >= EMERGENCY_TELEPORT_DISTANCE_SQ || failedPathTicks >= 30;
    }

    private boolean teleportNearOwner(ServerPlayerEntity owner) {
        BlockPos ownerPos = owner.getBlockPos();
        for (BlockPos candidate : BlockPos.iterate(ownerPos.add(-2, -1, -2), ownerPos.add(2, 2, 2))) {
            if (!canTeleportTo(candidate)) {
                continue;
            }
            this.companion.refreshPositionAndAngles(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D, owner.getYaw(), this.companion.getPitch());
            this.companion.getNavigation().stop();
            return true;
        }
        return false;
    }

    private boolean canTeleportTo(BlockPos candidate) {
        BlockState feet = this.companion.getWorld().getBlockState(candidate);
        BlockState head = this.companion.getWorld().getBlockState(candidate.up());
        BlockState ground = this.companion.getWorld().getBlockState(candidate.down());
        return !feet.blocksMovement()
            && !head.blocksMovement()
            && ground.blocksMovement();
    }

    private static double square(double value) {
        return value * value;
    }
}
