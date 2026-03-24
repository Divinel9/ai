package dev.aicompanion.mod.observation.pathfinding;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class ObservationPathRecommender {
    public static final int AVOIDANCE_DISTANCE = 10;
    public static final int PATH_GRID_SIZE = 32;
    public static final double LAVA_PENALTY = 100.0D;
    public static final double HOSTILE_PENALTY = 50.0D;

    public List<BlockPos> recommend(BlockPos start, BlockPos goal, List<BlockPos> threats) {
        if (start == null || goal == null) {
            return List.of();
        }
        List<BlockPos> directPath = straightPath(start, goal);
        if (directPath.stream().allMatch(point -> isPathSafe(point, threats))) {
            return directPath;
        }
        BlockPos detour = buildDetour(start, threats);
        Set<BlockPos> path = new LinkedHashSet<>(straightPath(start, detour));
        path.addAll(straightPath(detour, goal));
        return List.copyOf(path);
    }

    public boolean isPathSafe(BlockPos point, List<BlockPos> threats) {
        if (point == null || threats == null || threats.isEmpty()) {
            return true;
        }
        return threats.stream().filter(pos -> pos != null).allMatch(threat -> point.getSquaredDistance(threat) >= AVOIDANCE_DISTANCE * AVOIDANCE_DISTANCE);
    }

    public PathRecommendation recommendSafePath(BlockPos start, BlockPos goal, List<BlockPos> lavaBlocks, List<BlockPos> hostilePositions) {
        List<BlockPos> allThreats = new ArrayList<>();
        if (lavaBlocks != null) {
            allThreats.addAll(lavaBlocks);
        }
        if (hostilePositions != null) {
            allThreats.addAll(hostilePositions);
        }
        List<BlockPos> waypoints = recommend(start, goal, allThreats);
        double safeScore = calculateSafeScore(waypoints, lavaBlocks, hostilePositions);
        return new PathRecommendation(waypoints, safeScore);
    }

    public String emitRecommendationCode(PathRecommendation recommendation) {
        if (recommendation == null) {
            return "observation:path_recommended:safe_score=0.0:waypoints=0";
        }
        return "observation:path_recommended:safe_score="
            + String.format(java.util.Locale.ROOT, "%.1f", recommendation.safeScore())
            + ":waypoints=" + recommendation.waypoints().size();
    }

    public double calculateSafeScore(List<BlockPos> path, List<BlockPos> lavaBlocks, List<BlockPos> hostilePositions) {
        if (path == null || path.isEmpty()) {
            return 0.0D;
        }
        double penalty = 0.0D;
        for (BlockPos point : path) {
            if (point == null) {
                continue;
            }
            if (isNearAny(point, lavaBlocks)) {
                penalty += LAVA_PENALTY;
            }
            if (isNearAny(point, hostilePositions)) {
                penalty += HOSTILE_PENALTY;
            }
        }
        return Math.max(0.0D, 1000.0D - penalty) / 10.0D;
    }

    public int countThreatenedWaypoints(List<BlockPos> path, List<BlockPos> lavaBlocks, List<BlockPos> hostilePositions) {
        if (path == null || path.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (BlockPos point : path) {
            if (point == null) {
                continue;
            }
            if (isNearAny(point, lavaBlocks) || isNearAny(point, hostilePositions)) {
                count++;
            }
        }
        return count;
    }

    public String summarize(PathRecommendation recommendation, List<BlockPos> lavaBlocks, List<BlockPos> hostilePositions) {
        if (recommendation == null) {
            return "observation:path_summary:waypoints=0:threatened=0";
        }
        return "observation:path_summary:waypoints=" + recommendation.waypoints().size()
            + ":threatened=" + countThreatenedWaypoints(recommendation.waypoints(), lavaBlocks, hostilePositions)
            + ":safe_score=" + String.format(java.util.Locale.ROOT, "%.1f", recommendation.safeScore());
    }

    private BlockPos buildDetour(BlockPos start, List<BlockPos> threats) {
        BlockPos positive = start.add(0, 0, AVOIDANCE_DISTANCE);
        if (isPathSafe(positive, threats)) {
            return positive;
        }
        BlockPos negative = start.add(0, 0, -AVOIDANCE_DISTANCE);
        if (isPathSafe(negative, threats)) {
            return negative;
        }
        return start.add(AVOIDANCE_DISTANCE, 0, 0);
    }

    private List<BlockPos> straightPath(BlockPos start, BlockPos goal) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos cursor = start.toImmutable();
        path.add(cursor);
        while (!cursor.equals(goal)) {
            int nextX = cursor.getX() + Integer.compare(goal.getX(), cursor.getX());
            int nextY = cursor.getY() + Integer.compare(goal.getY(), cursor.getY());
            int nextZ = cursor.getZ() + Integer.compare(goal.getZ(), cursor.getZ());
            cursor = new BlockPos(nextX, nextY, nextZ);
            path.add(cursor);
        }
        return List.copyOf(path);
    }

    private boolean isNearAny(BlockPos point, List<BlockPos> threats) {
        if (point == null || threats == null || threats.isEmpty()) {
            return false;
        }
        return threats.stream().filter(pos -> pos != null).anyMatch(threat -> point.getSquaredDistance(threat) <= AVOIDANCE_DISTANCE * AVOIDANCE_DISTANCE);
    }

    public record PathRecommendation(List<BlockPos> waypoints, double safeScore) {
        public PathRecommendation {
            waypoints = List.copyOf(waypoints == null ? List.of() : waypoints);
        }
    }
}
