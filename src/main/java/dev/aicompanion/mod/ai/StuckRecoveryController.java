package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class StuckRecoveryController {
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

        double desiredDistance = companion.getDesiredFollowDistance();
        if (companion.squaredDistanceTo(owner) <= desiredDistance * desiredDistance) {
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
            companion.getNavigation().startMovingTo(owner, 1.08D);
        } else if (this.stationaryTicks == 35) {
            companion.jump();
            companion.getNavigation().startMovingTo(owner, 1.12D);
        } else if (this.stationaryTicks == 50) {
            if (teleportNearOwner(companion, owner)) {
                this.reset(companion.getPos());
                return;
            }
        } else if (this.stationaryTicks > 80 || companion.squaredDistanceTo(owner) > 576.0D) {
            teleportNearOwner(companion, owner);
            this.reset(companion.getPos());
        }
    }

    private boolean teleportNearOwner(CompanionEntity companion, ServerPlayerEntity owner) {
        BlockPos ownerPos = owner.getBlockPos();
        for (BlockPos candidate : BlockPos.iterate(ownerPos.add(-2, -1, -2), ownerPos.add(2, 2, 2))) {
            BlockState feet = owner.getWorld().getBlockState(candidate);
            BlockState head = owner.getWorld().getBlockState(candidate.up());
            BlockState ground = owner.getWorld().getBlockState(candidate.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                companion.refreshPositionAndAngles(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D, owner.getYaw(), companion.getPitch());
                companion.getNavigation().stop();
                return true;
            }
        }
        return false;
    }

    private void reset(Vec3d pos) {
        this.lastPos = pos;
        this.stationaryTicks = 0;
    }
}
