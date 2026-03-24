package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.border.WorldBorder;

/**
 * Checks if a companion is within safe spatial bounds.
 * Validates world border, void distance, and build height limits.
 */
public final class SafetyBoundaryChecker {

    private static final double WORLD_BORDER_MARGIN = 8.0;
    private static final int VOID_Y_THRESHOLD = -64;
    private static final int BUILD_HEIGHT_MARGIN = 4;
    private static final double MAX_DISTANCE_FROM_OWNER = 256.0;

    private int outOfBoundsCount;
    private int voidWarningCount;
    private int borderWarningCount;

    /**
     * Check if the companion is within all safe bounds.
     *
     * @return 0 if safe, 1 if near world border, 2 if near void, 3 if above build limit, 4 if too far from owner
     */
    public int check(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        try {
            int result = checkWorldBorder(companion);
            if (result != 0) {
                return result;
            }
            result = checkVoid(companion);
            if (result != 0) {
                return result;
            }
            result = checkBuildHeight(companion);
            if (result != 0) {
                return result;
            }
            result = checkOwnerDistance(companion);
            return result;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyBoundaryChecker: check failed", e);
            return 0;
        }
    }

    /**
     * Check if a target position is safe before moving there.
     *
     * @return true if the position is within safe bounds
     */
    public boolean isPositionSafe(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return false;
        }
        try {
            WorldBorder border = world.getWorldBorder();
            if (!border.contains(pos)) {
                return false;
            }
            if (pos.getY() <= VOID_Y_THRESHOLD) {
                return false;
            }
            if (pos.getY() >= world.getTopYInclusive() - BUILD_HEIGHT_MARGIN) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Check if the companion is within the world border.
     */
    public int checkWorldBorder(CompanionEntity companion) {
        try {
            WorldBorder border = companion.getWorld().getWorldBorder();
            double x = companion.getX();
            double z = companion.getZ();
            double distToBorder = border.getDistanceInsideBorder(x, z);
            if (distToBorder < WORLD_BORDER_MARGIN) {
                this.borderWarningCount++;
                this.outOfBoundsCount++;
                return 1;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyBoundaryChecker: world border check failed", e);
        }
        return 0;
    }

    /**
     * Check if the companion is too close to the void.
     */
    public int checkVoid(CompanionEntity companion) {
        try {
            if (companion.getBlockPos().getY() <= VOID_Y_THRESHOLD) {
                this.voidWarningCount++;
                this.outOfBoundsCount++;
                return 2;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyBoundaryChecker: void check failed", e);
        }
        return 0;
    }

    /**
     * Check if the companion is above the build height limit.
     */
    public int checkBuildHeight(CompanionEntity companion) {
        try {
            int topY = companion.getWorld().getTopYInclusive();
            if (companion.getBlockPos().getY() >= topY - BUILD_HEIGHT_MARGIN) {
                this.outOfBoundsCount++;
                return 3;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyBoundaryChecker: build height check failed", e);
        }
        return 0;
    }

    /**
     * Check if the companion is too far from its owner.
     */
    public int checkOwnerDistance(CompanionEntity companion) {
        try {
            var owner = companion.getOwnerPlayer();
            if (owner != null) {
                double distSq = companion.squaredDistanceTo(owner);
                if (distSq > MAX_DISTANCE_FROM_OWNER * MAX_DISTANCE_FROM_OWNER) {
                    this.outOfBoundsCount++;
                    return 4;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyBoundaryChecker: owner distance check failed", e);
        }
        return 0;
    }

    public int outOfBoundsCount() {
        return this.outOfBoundsCount;
    }

    public int voidWarningCount() {
        return this.voidWarningCount;
    }

    public int borderWarningCount() {
        return this.borderWarningCount;
    }
}
