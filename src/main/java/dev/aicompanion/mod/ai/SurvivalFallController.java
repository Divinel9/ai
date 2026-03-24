package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurvivalFallController {
    private static final double SAFE_FALL_DISTANCE = 3.0D;
    private static final double DANGEROUS_FALL_DISTANCE = 6.0D;
    private static final double LETHAL_FALL_DISTANCE = 23.0D;
    private static final int EDGE_SCAN_RADIUS = 2;
    private static final int TICK_INTERVAL = 5;
    private double lastY;
    private boolean wasFalling;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "fall:skip";
            }

            double currentY = companion.getY();
            double velocityY = companion.getVelocity().y;
            boolean isFalling = velocityY < -0.5D;

            if (isFalling && !this.wasFalling) {
                double fallHeight = this.lastY - currentY;
                if (fallHeight > LETHAL_FALL_DISTANCE) {
                    return "fall:lethal:suggest_mlg";
                }
                if (fallHeight > DANGEROUS_FALL_DISTANCE) {
                    return "fall:dangerous:height=" + (int) fallHeight;
                }
            }

            this.wasFalling = isFalling;
            if (!isFalling) {
                this.lastY = currentY;
            }

            if (isNearCliffEdge(companion.getWorld(), companion.getBlockPos())) {
                return "fall:warning:cliff_edge";
            }

            return "fall:safe";
        } catch (Exception e) {
            return "fall:error";
        }
    }

    private boolean isNearCliffEdge(World world, BlockPos pos) {
        for (int dx = -EDGE_SCAN_RADIUS; dx <= EDGE_SCAN_RADIUS; dx++) {
            for (int dz = -EDGE_SCAN_RADIUS; dz <= EDGE_SCAN_RADIUS; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos adjacent = pos.add(dx, 0, dz);
                int dropDepth = 0;
                for (int dy = 1; dy <= (int) DANGEROUS_FALL_DISTANCE; dy++) {
                    if (world.getBlockState(adjacent.down(dy)).isAir()) {
                        dropDepth++;
                    } else {
                        break;
                    }
                }
                if (dropDepth >= DANGEROUS_FALL_DISTANCE) {
                    return true;
                }
            }
        }
        return false;
    }

    public double calculateSafeJumpDistance(double height) {
        if (height <= SAFE_FALL_DISTANCE) return height;
        return SAFE_FALL_DISTANCE;
    }

    public boolean isFalling(CompanionEntity companion) {
        return companion.getVelocity().y < -0.5D;
    }
}
