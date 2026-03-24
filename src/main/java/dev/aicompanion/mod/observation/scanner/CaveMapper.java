package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class CaveMapper {
    public static final int CAVE_MAP_MAX_DEPTH = 64;
    private static final int BRANCH_THRESHOLD = 3;
    private static final int DEAD_END_THRESHOLD = 1;
    private static final int MAX_FLOOD_FILL_BLOCKS = 2048;
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 20;
    private static final int CACHE_VALID_TICKS = 40;
    private static final double UNDERGROUND_Y_THRESHOLD = 50.0D;
    private long lastMapTick = Long.MIN_VALUE;
    private CaveMap cachedMap = new CaveMap(List.of(), List.of(), List.of());

    public CaveMap mapCave(ServerWorld world, BlockPos entrance, int maxDepth) {
        long tick = world == null ? 0L : world.getTime();
        if (entrance != null && entrance.getY() > UNDERGROUND_Y_THRESHOLD) {
            return new CaveMap(List.of(), List.of(), List.of());
        }
        if (!shouldRun(tick) && tick - this.lastMapTick <= CACHE_VALID_TICKS) {
            return this.cachedMap;
        }
        if (world == null || entrance == null) {
            return new CaveMap(List.of(), List.of(), List.of());
        }
        int safeDepth = Math.max(1, Math.min(CAVE_MAP_MAX_DEPTH, maxDepth));
        Map<BlockPos, Integer> connectivity = new java.util.LinkedHashMap<>();
        Set<BlockPos> hazards = new HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(entrance.toImmutable());
        while (!queue.isEmpty() && visited.size() < MAX_FLOOD_FILL_BLOCKS) {
            BlockPos current = queue.removeFirst();
            if (!visited.add(current) || Math.abs(current.getY() - entrance.getY()) > safeDepth || !isOpen(world.getBlockState(current))) {
                continue;
            }
            int openNeighbors = 0;
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = current.offset(direction);
                BlockState neighborState = world.getBlockState(neighbor);
                if (isOpen(neighborState)) {
                    openNeighbors++;
                    if (!visited.contains(neighbor)) {
                        queue.addLast(neighbor.toImmutable());
                    }
                }
                if (neighborState.isOf(Blocks.LAVA) || neighborState.isOf(Blocks.WATER)) {
                    hazards.add(current.toImmutable());
                }
            }
            connectivity.put(current.toImmutable(), openNeighbors);
        }
        this.lastMapTick = tick;
        this.cachedMap = mapCave(connectivity, hazards);
        return this.cachedMap;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    static CaveMap mapCave(Map<BlockPos, Integer> openNeighborCounts, Set<BlockPos> hazardSpots) {
        List<BlockPos> branches = new ArrayList<>();
        List<BlockPos> deadEnds = new ArrayList<>();
        Set<BlockPos> normalizedHazards = new HashSet<>();
        if (hazardSpots != null) {
            for (BlockPos hazardSpot : hazardSpots) {
                if (hazardSpot != null) {
                    normalizedHazards.add(hazardSpot.toImmutable());
                }
            }
        }
        if (openNeighborCounts != null) {
            for (Map.Entry<BlockPos, Integer> entry : openNeighborCounts.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                int openNeighbors = entry.getValue() == null ? 0 : entry.getValue();
                if (openNeighbors >= BRANCH_THRESHOLD) {
                    branches.add(entry.getKey().toImmutable());
                } else if (openNeighbors <= DEAD_END_THRESHOLD) {
                    deadEnds.add(entry.getKey().toImmutable());
                }
            }
        }
        return new CaveMap(branches, deadEnds, new ArrayList<>(normalizedHazards));
    }

    private static boolean isOpen(BlockState state) {
        return state.isAir() || state.isOf(Blocks.CAVE_AIR) || state.isOf(Blocks.VOID_AIR);
    }

    public record CaveMap(List<BlockPos> branchPoints, List<BlockPos> deadEnds, List<BlockPos> hazardSpots) {
        public CaveMap {
            branchPoints = sanitize(branchPoints);
            deadEnds = sanitize(deadEnds);
            hazardSpots = sanitize(hazardSpots);
        }

        private static List<BlockPos> sanitize(List<BlockPos> positions) {
            if (positions == null || positions.isEmpty()) {
                return List.of();
            }
            List<BlockPos> sanitized = new ArrayList<>();
            for (BlockPos position : positions) {
                if (position != null) {
                    sanitized.add(position.toImmutable());
                }
            }
            return List.copyOf(sanitized);
        }
    }
}
