package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.LadderBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Use ladders properly.
 * Detect ladder, climb up/down, transition to ground.
 */
public final class CompanionLadderUser {
    private static final double LADDER_DETECT_RANGE = 1.5;
    private static final double CLIMB_SPEED = 0.12;
    private static final int CHECK_INTERVAL = 4;

    private boolean onLadder;
    private boolean climbingUp;
    private int checkCooldown;
    private BlockPos ladderPos;

    public void tick(CompanionEntity companion) {
        try {
            if (this.checkCooldown > 0) {
                this.checkCooldown--;
                return;
            }
            this.checkCooldown = CHECK_INTERVAL;

            BlockPos feetPos = companion.getBlockPos();
            BlockState feetState = companion.getWorld().getBlockState(feetPos);

            boolean wasOnLadder = this.onLadder;
            this.onLadder = feetState.getBlock() instanceof LadderBlock;

            if (this.onLadder) {
                this.ladderPos = feetPos;
                applyClimbMovement(companion);
            } else if (wasOnLadder) {
                this.ladderPos = null;
                this.climbingUp = false;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionLadderUser] Swallowed exception", ignored); // safety
        }
    }

    private void applyClimbMovement(CompanionEntity companion) {
        Vec3d target = companion.getNavigation().getCurrentPath() != null
                ? companion.getNavigation().getCurrentPath().getTarget() != null
                    ? Vec3d.ofCenter(companion.getNavigation().getCurrentPath().getTarget())
                    : null
                : null;

        if (target != null) {
            this.climbingUp = target.y > companion.getY();
        }

        double yVel = this.climbingUp ? CLIMB_SPEED : -CLIMB_SPEED;
        companion.setVelocity(companion.getVelocity().x * 0.2, yVel, companion.getVelocity().z * 0.2);
    }

    public void setClimbDirection(boolean up) {
        this.climbingUp = up;
    }

    public boolean isOnLadder() {
        return this.onLadder;
    }

    public boolean isClimbingUp() {
        return this.onLadder && this.climbingUp;
    }

    public BlockPos ladderPos() {
        return this.ladderPos;
    }

    public String statusCode() {
        return "ladder:on=" + this.onLadder + ",up=" + this.climbingUp;
    }
}
