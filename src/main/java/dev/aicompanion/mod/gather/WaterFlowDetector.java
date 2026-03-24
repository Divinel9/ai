package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class WaterFlowDetector {
    private WaterFlowDetector() {
    }

    public static FlowDirection detectFlowDirection(ServerWorld world, BlockPos waterPos) {
        if (world == null || waterPos == null) {
            return FlowDirection.UNKNOWN;
        }
        BlockState state = world.getBlockState(waterPos);
        if (!state.isOf(Blocks.WATER)) {
            return FlowDirection.UNKNOWN;
        }
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(waterPos.offset(direction)).isAir()) {
                return FlowDirection.fromDirection(direction);
            }
        }
        return FlowDirection.STILL;
    }

    public static boolean isFlowing(ServerWorld world, BlockPos waterPos) {
        return isFlowing(detectFlowDirection(world, waterPos));
    }

    static boolean isFlowing(FlowDirection direction) {
        return direction != null && direction != FlowDirection.STILL && direction != FlowDirection.UNKNOWN;
    }

    public enum FlowDirection {
        NORTH,
        SOUTH,
        EAST,
        WEST,
        STILL,
        UNKNOWN;

        static FlowDirection fromDirection(Direction direction) {
            if (direction == null) {
                return UNKNOWN;
            }
            return switch (direction) {
                case NORTH -> NORTH;
                case SOUTH -> SOUTH;
                case EAST -> EAST;
                case WEST -> WEST;
                default -> UNKNOWN;
            };
        }

        public String statusCode() {
            return "env:water:flowing:" + name().toLowerCase(Locale.ROOT);
        }
    }
}
