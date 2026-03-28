package dev.aicompanion.mod.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom navigation that uses {@link CompanionPathNodeMaker} so the companion
 * can path through doors, fence gates, ladders, vines, and water.
 *
 * <p>Door and fence gate opening is handled automatically during navigation tick,
 * so ALL skills that navigate benefit without extra code.
 *
 * <p>Layer 1 (tactical) of the 2-layer pathfinding system.
 * {@link dev.aicompanion.mod.ai.PathfindingEngine} is Layer 2 (strategic/async).
 */
public final class CompanionNavigation extends MobNavigation {

    private static final int DOOR_CLOSE_DELAY = 30;

    private final List<BlockPos> openedDoors = new ArrayList<>();
    private int doorCloseCountdown;

    public CompanionNavigation(MobEntity entity, World world) {
        super(entity, world);
        setCanPathThroughDoors(true);
        setCanSwim(true);
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        CompanionPathNodeMaker nodeMaker = new CompanionPathNodeMaker();
        nodeMaker.setCanEnterOpenDoors(true);
        nodeMaker.setCanOpenDoors(true);
        nodeMaker.setCanSwim(true);
        nodeMaker.setCanWalkOverFences(false);
        this.nodeMaker = nodeMaker;
        return new PathNodeNavigator(nodeMaker, range);
    }

    @Override
    public void tick() {
        super.tick();
        if (isFollowingPath()) {
            tickDoorInteraction();
        }
        tickDoorClose();
    }

    /**
     * Scans for closed doors and fence gates within 1 block of the entity
     * and opens them automatically during navigation.
     */
    private void tickDoorInteraction() {
        BlockPos pos = this.entity.getBlockPos();
        World world = this.entity.getWorld();
        for (int dy = 0; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos check = pos.add(dx, dy, dz);
                    BlockState state = world.getBlockState(check);
                    if (state.getBlock() instanceof DoorBlock) {
                        double d = this.entity.getPos().squaredDistanceTo(
                            check.getX() + 0.5, check.getY(), check.getZ() + 0.5);
                        if (d < 4.0 && !isIronDoor(state) && !isDoorOpen(state)) {
                            openDoor(world, check, state);
                        }
                    } else if (state.getBlock() instanceof FenceGateBlock) {
                        double d = this.entity.getPos().squaredDistanceTo(
                            check.getX() + 0.5, check.getY(), check.getZ() + 0.5);
                        if (d < 4.0) {
                            try {
                                boolean open = state.get(FenceGateBlock.OPEN);
                                if (!open) {
                                    world.setBlockState(check, state.with(FenceGateBlock.OPEN, true));
                                    this.openedDoors.add(check);
                                    this.doorCloseCountdown = DOOR_CLOSE_DELAY;
                                }
                            } catch (Exception ignored) {
                                AiCompanionMod.LOGGER.debug("[CompanionNavigation] Swallowed exception", ignored);
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean isIronDoor(BlockState state) {
        return state.getBlock().getTranslationKey().contains("iron");
    }

    private boolean isDoorOpen(BlockState state) {
        try {
            return state.get(DoorBlock.OPEN);
        } catch (Exception e) {
            return false;
        }
    }

    private void openDoor(World world, BlockPos pos, BlockState state) {
        try {
            world.setBlockState(pos, state.with(DoorBlock.OPEN, true));
            BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
            BlockState otherState = world.getBlockState(other);
            if (otherState.getBlock() instanceof DoorBlock) {
                world.setBlockState(other, otherState.with(DoorBlock.OPEN, true));
            }
            this.openedDoors.add(pos);
            this.doorCloseCountdown = DOOR_CLOSE_DELAY;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionNavigation] Swallowed exception", ignored);
        }
    }

    private void tickDoorClose() {
        if (this.openedDoors.isEmpty()) {
            return;
        }
        this.doorCloseCountdown--;
        if (this.doorCloseCountdown <= 0) {
            for (BlockPos doorPos : openedDoors) {
                closeDoor(this.entity.getWorld(), doorPos);
            }
            this.openedDoors.clear();
        }
    }

    private void closeDoor(World world, BlockPos pos) {
        try {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && isDoorOpen(state)) {
                world.setBlockState(pos, state.with(DoorBlock.OPEN, false));
                BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
                BlockState otherState = world.getBlockState(other);
                if (otherState.getBlock() instanceof DoorBlock) {
                    world.setBlockState(other, otherState.with(DoorBlock.OPEN, false));
                }
            } else if (state.getBlock() instanceof FenceGateBlock) {
                world.setBlockState(pos, state.with(FenceGateBlock.OPEN, false));
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionNavigation] Swallowed exception", ignored);
        }
    }
}
