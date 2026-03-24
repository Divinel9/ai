package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.ScaffoldingBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Handle vertical movement: ladders, scaffolding, and jumping over 1-block gaps.
 */
public final class PathfindingClimbController {
    private static final long CHECK_INTERVAL_TICKS = 5L;
    private static final double CLIMB_SPEED = 0.6D;
    private static final int MAX_LADDER_HEIGHT = 32;

    private long lastCheckTick;
    private boolean currentlyClimbing;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            BlockPos pos = companion.getBlockPos();
            World world = companion.getWorld();

            if (isOnClimbable(world, pos)) {
                currentlyClimbing = true;
                companion.getBehaviorSettings().setLastWorkCycleSummary("climb:ascending");
                return 1;
            }

            if (shouldJumpOver(companion)) {
                companion.getJumpControl().setActive();
                companion.getBehaviorSettings().setLastWorkCycleSummary("climb:jump_over");
                currentlyClimbing = false;
                return 2;
            }

            currentlyClimbing = false;
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public boolean isCurrentlyClimbing() {
        return currentlyClimbing;
    }

    public boolean isOnClimbable(World world, BlockPos pos) {
        try {
            if (world == null || pos == null) return false;
            BlockState state = world.getBlockState(pos);
            return state.getBlock() instanceof LadderBlock
                || state.getBlock() instanceof ScaffoldingBlock
                || state.isOf(Blocks.VINE);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean hasLadderNearby(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return false;
            BlockPos center = companion.getBlockPos();
            World world = companion.getWorld();
            for (Direction dir : Direction.Type.HORIZONTAL) {
                BlockPos check = center.offset(dir);
                if (isOnClimbable(world, check)) return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    public int measureLadderHeight(World world, BlockPos ladderBase) {
        try {
            if (world == null || ladderBase == null) return 0;
            int height = 0;
            BlockPos check = ladderBase;
            while (height < MAX_LADDER_HEIGHT && isOnClimbable(world, check)) {
                height++;
                check = check.up();
            }
            return height;
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean shouldJumpOver(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return false;
            Direction facing = companion.getHorizontalFacing();
            BlockPos ahead = companion.getBlockPos().offset(facing);
            World world = companion.getWorld();
            BlockState aheadState = world.getBlockState(ahead);
            BlockState aboveAhead = world.getBlockState(ahead.up());
            return aheadState.isSolidBlock(world, ahead)
                && !aboveAhead.isSolidBlock(world, ahead.up())
                && !world.getBlockState(ahead.up(2)).isSolidBlock(world, ahead.up(2));
        } catch (Exception e) {
            return false;
        }
    }
}
