package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Handle water navigation for the companion.
 * Swim to surface when submerged, navigate across water, decide swim vs boat.
 */
public final class PathfindingSwimController {
    private static final long CHECK_INTERVAL_TICKS = 5L;
    private static final double SWIM_SPEED = 0.8D;
    private static final int MAX_WATER_WIDTH_FOR_SWIM = 16;
    private static final int SURFACE_SEARCH_DEPTH = 8;

    private long lastCheckTick;
    private boolean currentlySwimming;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            if (companion.isTouchingWater()) {
                currentlySwimming = true;
                return handleSubmerged(companion);
            } else {
                currentlySwimming = false;
                return 0;
            }
        } catch (Exception e) {
            return -99;
        }
    }

    public boolean isCurrentlySwimming() {
        return currentlySwimming;
    }

    public boolean shouldSwim(CompanionEntity companion, BlockPos target) {
        try {
            if (companion == null || target == null || companion.getWorld() == null) return false;
            int waterWidth = measureWaterWidth(companion.getWorld(), companion.getBlockPos(),
                companion.getHorizontalFacing());
            return waterWidth <= MAX_WATER_WIDTH_FOR_SWIM;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean shouldUseBoat(CompanionEntity companion, BlockPos target) {
        try {
            if (companion == null || target == null || companion.getWorld() == null) return false;
            int waterWidth = measureWaterWidth(companion.getWorld(), companion.getBlockPos(),
                companion.getHorizontalFacing());
            return waterWidth > MAX_WATER_WIDTH_FOR_SWIM;
        } catch (Exception e) {
            return false;
        }
    }

    private int handleSubmerged(CompanionEntity companion) {
        try {
            if (companion.isSubmergedInWater()) {
                BlockPos surface = findSurface(companion.getWorld(), companion.getBlockPos());
                if (surface != null) {
                    companion.getNavigation().startMovingTo(
                        surface.getX() + 0.5D, surface.getY(), surface.getZ() + 0.5D, SWIM_SPEED);
                    companion.getBehaviorSettings().setLastWorkCycleSummary("swim:surface_seeking");
                    return 1;
                }
                companion.getJumpControl().setActive();
                companion.getBehaviorSettings().setLastWorkCycleSummary("swim:emergency_jump");
                return 2;
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary("swim:surface_swimming");
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    private BlockPos findSurface(World world, BlockPos pos) {
        BlockPos check = pos.up();
        for (int i = 0; i < SURFACE_SEARCH_DEPTH; i++) {
            if (!world.getBlockState(check).isOf(Blocks.WATER)) {
                return check;
            }
            check = check.up();
        }
        return null;
    }

    private int measureWaterWidth(World world, BlockPos start, Direction direction) {
        int width = 0;
        BlockPos check = start.offset(direction);
        while (width < MAX_WATER_WIDTH_FOR_SWIM + 1 && world.getBlockState(check).isOf(Blocks.WATER)) {
            width++;
            check = check.offset(direction);
        }
        return width;
    }
}
