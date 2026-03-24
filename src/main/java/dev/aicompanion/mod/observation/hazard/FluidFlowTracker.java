package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class FluidFlowTracker {
    public static final int FLUID_TRACK_RADIUS = 16;
    private static final double FLOW_ALERT_DISTANCE = 5.0D;
    private static final double LAVA_DANGER_MULTIPLIER = 3.0D;

    public List<FluidFlow> trackFlows(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<FluidFlow> flows = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos pos = center.add(x, 0, z);
                BlockState state = world.getBlockState(pos);
                if (state.isOf(Blocks.WATER) || state.isOf(Blocks.LAVA)) {
                    flows.add(new FluidFlow(
                        state.isOf(Blocks.LAVA) ? "lava" : "water",
                        inferDirection(world, pos),
                        pos,
                        flowSpeed(world, pos),
                        isMovingToward(pos, center, inferDirection(world, pos))
                    ));
                }
            }
        }
        return List.copyOf(flows);
    }

    static FluidFlow sample(String type, Direction direction, BlockPos pos) {
        return new FluidFlow(type, direction, pos, 0.0D, false);
    }

    private static Direction inferDirection(ServerWorld world, BlockPos pos) {
        int bestY = pos.getY();
        Direction bestDirection = Direction.DOWN;
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos candidate = pos.offset(direction);
            if (candidate.getY() <= bestY && world.getBlockState(candidate).isAir()) {
                bestY = candidate.getY();
                bestDirection = direction;
            }
        }
        return bestDirection;
    }

    public String summarize(List<FluidFlow> flows, BlockPos companionPos) {
        long threatening = flows == null ? 0L : flows.stream()
            .filter(flow -> flow != null && flow.towardCompanion() && flow.pos().isWithinDistance(companionPos, FLOW_ALERT_DISTANCE))
            .count();
        return "observation:fluid_flow:count=" + (flows == null ? 0 : flows.size())
            + ":toward_companion=" + threatening;
    }

    private static double flowSpeed(ServerWorld world, BlockPos pos) {
        int currentLevel = world.getFluidState(pos).getLevel();
        int lowestNeighbor = currentLevel;
        for (Direction direction : Direction.Type.HORIZONTAL) {
            lowestNeighbor = Math.min(lowestNeighbor, world.getFluidState(pos.offset(direction)).getLevel());
        }
        return Math.max(0.0D, currentLevel - lowestNeighbor);
    }

    private static boolean isMovingToward(BlockPos fluidPos, BlockPos targetPos, Direction direction) {
        if (fluidPos == null || targetPos == null || direction == null) {
            return false;
        }
        BlockPos next = fluidPos.offset(direction);
        return next.getSquaredDistance(targetPos) < fluidPos.getSquaredDistance(targetPos);
    }

    public record FluidFlow(String fluidType, Direction direction, BlockPos pos, double speed, boolean towardCompanion) {
        public FluidFlow {
            fluidType = fluidType == null || fluidType.isBlank() ? "water" : fluidType;
            direction = direction == null ? Direction.DOWN : direction;
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            speed = Math.max(0.0D, speed);
        }

        public double riskScore() {
            double base = "lava".equals(fluidType) ? LAVA_DANGER_MULTIPLIER : 1.0D;
            return Math.min(1.0D, (speed / 8.0D) * base + (towardCompanion ? 0.25D : 0.0D));
        }
    }
}
