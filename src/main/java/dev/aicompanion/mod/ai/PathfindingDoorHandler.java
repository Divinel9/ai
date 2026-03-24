package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Handle doors and fence gates during navigation.
 * Opens doors when approaching, closes after passing.
 */
public final class PathfindingDoorHandler {
    private static final double APPROACH_DISTANCE_SQ = 4.0D;
    private static final long CLOSE_DELAY_TICKS = 30L;
    private static final long CHECK_INTERVAL_TICKS = 5L;

    private BlockPos lastOpenedDoor;
    private long doorOpenedTick;
    private long lastCheckTick;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            int result = tryOpenAhead(companion);
            tryCloseAfterPassing(companion, gameTime);
            return result;
        } catch (Exception e) {
            return -99;
        }
    }

    public int tryOpenAhead(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return -1;
            World world = companion.getWorld();
            Direction facing = companion.getHorizontalFacing();
            BlockPos ahead = companion.getBlockPos().offset(facing);

            BlockState state = world.getBlockState(ahead);
            if (state.getBlock() instanceof DoorBlock door) {
                if (!state.get(DoorBlock.OPEN)) {
                    door.setOpen(companion, world, state, ahead, true);
                    lastOpenedDoor = state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? ahead.down() : ahead;
                    doorOpenedTick = world.getTime();
                    companion.getBehaviorSettings().setLastWorkCycleSummary("pathfinding:door:opened");
                    return 1;
                }
            } else if (state.getBlock() instanceof FenceGateBlock) {
                if (!state.get(FenceGateBlock.OPEN)) {
                    world.setBlockState(ahead, state.with(FenceGateBlock.OPEN, true));
                    lastOpenedDoor = ahead;
                    doorOpenedTick = world.getTime();
                    companion.getBehaviorSettings().setLastWorkCycleSummary("pathfinding:gate:opened");
                    return 1;
                }
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    private void tryCloseAfterPassing(CompanionEntity companion, long gameTime) {
        try {
            if (lastOpenedDoor == null) return;
            if (gameTime - doorOpenedTick < CLOSE_DELAY_TICKS) return;
            double distSq = companion.getBlockPos().getSquaredDistance(lastOpenedDoor);
            if (distSq > APPROACH_DISTANCE_SQ) {
                closeDoor(companion.getWorld(), lastOpenedDoor);
                lastOpenedDoor = null;
            }
        } catch (Exception ignored) {
            lastOpenedDoor = null;
        }
    }

    private void closeDoor(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock && state.get(DoorBlock.OPEN)) {
            world.setBlockState(pos, state.with(DoorBlock.OPEN, false));
        } else if (state.getBlock() instanceof FenceGateBlock && state.get(FenceGateBlock.OPEN)) {
            world.setBlockState(pos, state.with(FenceGateBlock.OPEN, false));
        }
    }
}
