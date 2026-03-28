package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Navigate through doors.
 * Open, pass through, close behind. Handle iron doors.
 */
public final class CompanionDoorNavigator {
    private static final double DOOR_INTERACT_RANGE = 2.0;
    private static final int CLOSE_DELAY_TICKS = 30;
    private static final int CHECK_INTERVAL = 5;

    private BlockPos openedDoor;
    private int closeCountdown;
    private int checkCooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.checkCooldown > 0) {
                this.checkCooldown--;
            } else {
                this.checkCooldown = CHECK_INTERVAL;
                checkForDoors(companion);
            }

            if (this.openedDoor != null) {
                this.closeCountdown--;
                if (this.closeCountdown <= 0) {
                    closeDoor(companion.getWorld(), this.openedDoor);
                    this.openedDoor = null;
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDoorNavigator] Swallowed exception", ignored); // safety
        }
    }

    private void checkForDoors(CompanionEntity companion) {
        BlockPos pos = companion.getBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos check = pos.add(dx, 0, dz);
                BlockState state = companion.getWorld().getBlockState(check);
                if (state.getBlock() instanceof DoorBlock door) {
                    double dist = companion.getPos().squaredDistanceTo(
                            check.getX() + 0.5, check.getY(), check.getZ() + 0.5);
                    if (dist < DOOR_INTERACT_RANGE * DOOR_INTERACT_RANGE) {
                        if (!isIronDoor(state) && !isDoorOpen(state)) {
                            openDoor(companion.getWorld(), check, state);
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
            BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    ? pos.up() : pos.down();
            BlockState otherState = world.getBlockState(other);
            if (otherState.getBlock() instanceof DoorBlock) {
                world.setBlockState(other, otherState.with(DoorBlock.OPEN, true));
            }
            this.openedDoor = pos;
            this.closeCountdown = CLOSE_DELAY_TICKS;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDoorNavigator] Swallowed exception", ignored); // safety
        }
    }

    private void closeDoor(World world, BlockPos pos) {
        try {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && isDoorOpen(state)) {
                world.setBlockState(pos, state.with(DoorBlock.OPEN, false));
                BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                        ? pos.up() : pos.down();
                BlockState otherState = world.getBlockState(other);
                if (otherState.getBlock() instanceof DoorBlock) {
                    world.setBlockState(other, otherState.with(DoorBlock.OPEN, false));
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionDoorNavigator] Swallowed exception", ignored); // safety
        }
    }

    public boolean hasOpenDoor() {
        return this.openedDoor != null;
    }

    public String statusCode() {
        return "door_nav:open_door=" + (this.openedDoor != null)
                + ",close_in=" + this.closeCountdown;
    }
}
