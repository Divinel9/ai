package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoDoorCloser {
    public static final int DOOR_CHECK_RADIUS = 16;

    public List<BlockPos> findOpenDoors(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> doors = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos pos = center.add(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    if (isOpenDoor(state)) {
                        doors.add(pos.toImmutable());
                    }
                }
            }
        }
        return List.copyOf(doors);
    }

    static boolean isOpenDoor(BlockState state) {
        return state != null && state.getBlock() instanceof DoorBlock && state.contains(DoorBlock.OPEN) && state.get(DoorBlock.OPEN);
    }
}
