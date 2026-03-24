package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class DangerCorridorMapper {
    public static final int CORRIDOR_MAX_WIDTH = 2;
    private static final int CORRIDOR_MIN_LENGTH = 5;
    private static final double DANGER_CORRIDOR_SCAN_DEPTH = 20.0D;
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 30;
    private static final int CACHE_VALID_TICKS = 40;
    private long lastCorridorTick = Long.MIN_VALUE;
    private List<BlockPos> cachedCorridors = List.of();

    public List<BlockPos> mapDangerCorridors(ServerWorld world, BlockPos center, int radius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastCorridorTick <= CACHE_VALID_TICKS) {
            return this.cachedCorridors;
        }
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> corridors = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos candidate = center.add(x, 0, z);
                if (isDangerCorridor(world, candidate)) {
                    corridors.add(candidate.toImmutable());
                }
            }
        }
        this.lastCorridorTick = tick;
        this.cachedCorridors = List.copyOf(corridors);
        return this.cachedCorridors;
    }

    public CorridorAssessment assess(ServerWorld world, BlockPos start, EnvironmentRiskMap riskMap) {
        if (world == null || start == null) {
            return new CorridorAssessment(List.of(), false);
        }
        List<BlockPos> bestPath = List.of();
        for (Direction direction : Direction.Type.HORIZONTAL) {
            List<BlockPos> path = traceCorridor(world, start, direction, riskMap);
            if (path.size() > bestPath.size()) {
                bestPath = path;
            }
        }
        boolean detourAvailable = hasLowRiskDetour(start, bestPath, riskMap);
        return new CorridorAssessment(List.copyOf(bestPath), detourAvailable);
    }

    static boolean isDangerCorridor(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null || !world.getBlockState(pos).isAir()) {
            return false;
        }
        if (!world.getBlockState(pos.down()).blocksMovement() || !world.getBlockState(pos.up()).isAir()) {
            return false;
        }
        int widthX = corridorWidth(world, pos, Direction.EAST, Direction.WEST);
        int widthZ = corridorWidth(world, pos, Direction.SOUTH, Direction.NORTH);
        boolean corridor = (widthX >= 1 && widthX <= CORRIDOR_MAX_WIDTH) || (widthZ >= 1 && widthZ <= CORRIDOR_MAX_WIDTH);
        boolean hazardNearby = false;
        for (Direction direction : Direction.values()) {
            if (isHazard(world.getBlockState(pos.offset(direction)))) {
                hazardNearby = true;
                break;
            }
        }
        return corridor && hazardNearby;
    }

    private static boolean isHazard(BlockState state) {
        return state != null && (state.isOf(Blocks.LAVA) || state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE));
    }

    public record CorridorAssessment(List<BlockPos> path, boolean detourAvailable) {
        public CorridorAssessment {
            path = path == null ? List.of() : List.copyOf(path);
        }

        public boolean dangerous() {
            return path.size() >= CORRIDOR_MIN_LENGTH;
        }
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    private static int corridorWidth(ServerWorld world, BlockPos pos, Direction positive, Direction negative) {
        int width = 1;
        BlockPos cursor = pos;
        while (width <= CORRIDOR_MAX_WIDTH && isWalkableSlice(world, cursor.offset(positive))) {
            width++;
            cursor = cursor.offset(positive);
        }
        cursor = pos;
        while (width <= CORRIDOR_MAX_WIDTH && isWalkableSlice(world, cursor.offset(negative))) {
            width++;
            cursor = cursor.offset(negative);
        }
        return width;
    }

    private static boolean isWalkableSlice(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).isAir()
            && world.getBlockState(pos.up()).isAir()
            && world.getBlockState(pos.down()).blocksMovement();
    }

    private static List<BlockPos> traceCorridor(ServerWorld world, BlockPos start, Direction direction, EnvironmentRiskMap riskMap) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos cursor = start;
        for (int step = 0; step < (int) DANGER_CORRIDOR_SCAN_DEPTH; step++) {
            if (!isDangerCorridor(world, cursor)) {
                break;
            }
            if (riskMap != null && riskMap.getRiskScore(cursor) < EnvironmentRiskMap.HIGH_RISK_THRESHOLD && !path.isEmpty()) {
                break;
            }
            path.add(cursor.toImmutable());
            cursor = cursor.offset(direction);
        }
        return List.copyOf(path);
    }

    private static boolean hasLowRiskDetour(BlockPos start, List<BlockPos> path, EnvironmentRiskMap riskMap) {
        if (start == null || riskMap == null || path.isEmpty()) {
            return false;
        }
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos adjacent = start.offset(direction);
            if (!path.contains(adjacent) && riskMap.getRiskScore(adjacent) < EnvironmentRiskMap.HIGH_RISK_THRESHOLD) {
                return true;
            }
        }
        return false;
    }
}
