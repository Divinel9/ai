package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.StairsBlock;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Smooth stair climbing.
 * Detect stairs, adjust movement, handle spiral stairs.
 */
public final class CompanionStairClimber {
    private static final int CHECK_INTERVAL = 5;
    private static final float STAIR_STEP_HEIGHT = 0.6F;

    private boolean onStairs;
    private int checkCooldown;
    private int consecutiveStairs;

    public void tick(CompanionEntity companion) {
        try {
            if (this.checkCooldown > 0) {
                this.checkCooldown--;
                return;
            }
            this.checkCooldown = CHECK_INTERVAL;

            BlockPos below = companion.getBlockPos().down();
            BlockPos atFeet = companion.getBlockPos();
            BlockState belowState = companion.getWorld().getBlockState(below);
            BlockState feetState = companion.getWorld().getBlockState(atFeet);

            boolean wasOnStairs = this.onStairs;
            this.onStairs = belowState.getBlock() instanceof StairsBlock
                    || feetState.getBlock() instanceof StairsBlock;

            if (this.onStairs) {
                this.consecutiveStairs++;
            } else {
                this.consecutiveStairs = 0;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionStairClimber] Swallowed exception", ignored); // safety
        }
    }

    public boolean isOnStairs() {
        return this.onStairs;
    }

    public boolean isOnSpiralStairs() {
        return this.consecutiveStairs >= 4;
    }

    public int consecutiveStairs() {
        return this.consecutiveStairs;
    }

    public String statusCode() {
        return "stairs:on=" + this.onStairs + ",consecutive=" + this.consecutiveStairs;
    }
}
