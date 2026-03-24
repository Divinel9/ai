package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class SafePathFinder {
    public static final double RISK_WEIGHT = 0.3D;
    public static final double DISTANCE_WEIGHT = 0.7D;
    public static final int MAX_PATH_LENGTH = 64;
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 35;

    public List<BlockPos> findSafePath(BlockPos from, BlockPos to, EnvironmentRiskMap riskMap) {
        if (from == null || to == null) {
            return List.of();
        }
        List<BlockPos> path = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        BlockPos cursor = from.toImmutable();
        path.add(cursor);
        visited.add(cursor);
        int guard = 0;
        while (!cursor.equals(to) && guard++ < MAX_PATH_LENGTH) {
            BlockPos next = stepToward(cursor, to);
            if (riskMap != null && (riskMap.getRiskScore(next) >= EnvironmentRiskMap.HIGH_RISK_THRESHOLD || visited.contains(next))) {
                next = chooseDetour(cursor, to, riskMap, visited);
            }
            if (visited.contains(next) && !next.equals(to)) {
                break;
            }
            cursor = next.toImmutable();
            path.add(cursor);
            visited.add(cursor);
        }
        return List.copyOf(path);
    }

    public double scorePath(List<BlockPos> path, EnvironmentRiskMap riskMap, BlockPos goal) {
        if (path == null || path.isEmpty()) {
            return 0.0D;
        }
        double riskPenalty = 0.0D;
        Set<BlockPos> visited = new HashSet<>();
        int revisits = 0;
        for (BlockPos point : path) {
            if (point != null && riskMap != null) {
                riskPenalty += riskMap.getRiskScore(point);
            }
            if (point != null && !visited.add(point.toImmutable())) {
                revisits++;
            }
        }
        double averageRisk = riskPenalty / Math.max(1, path.size());
        double distancePenalty = goal == null || path.isEmpty()
            ? 0.0D
            : path.getLast().getSquaredDistance(goal);
        double revisitPenalty = revisits * 8.0D;
        double weighted = (averageRisk * RISK_WEIGHT) + (distancePenalty * DISTANCE_WEIGHT / 100.0D) + revisitPenalty;
        return Math.max(0.0D, 100.0D - weighted);
    }

    public String summarize(List<BlockPos> path, EnvironmentRiskMap riskMap, BlockPos goal) {
        return "observation:safe_path:length=" + (path == null ? 0 : path.size())
            + ":score=" + String.format(java.util.Locale.ROOT, "%.1f", scorePath(path, riskMap, goal));
    }

    private BlockPos stepToward(BlockPos from, BlockPos to) {
        return new BlockPos(
            from.getX() + Integer.compare(to.getX(), from.getX()),
            from.getY() + Integer.compare(to.getY(), from.getY()),
            from.getZ() + Integer.compare(to.getZ(), from.getZ())
        );
    }

    private BlockPos chooseDetour(BlockPos cursor, BlockPos goal, EnvironmentRiskMap riskMap, Set<BlockPos> visited) {
        List<BlockPos> candidates = List.of(
            cursor.add(0, 0, 1),
            cursor.add(0, 0, -1),
            cursor.add(1, 0, 0),
            cursor.add(-1, 0, 0),
            cursor.add(1, 0, 1),
            cursor.add(1, 0, -1),
            cursor.add(-1, 0, 1),
            cursor.add(-1, 0, -1)
        );
        BlockPos best = stepToward(cursor, goal);
        double bestScore = candidateScore(best, goal, riskMap, visited);
        for (BlockPos candidate : candidates) {
            double score = candidateScore(candidate, goal, riskMap, visited);
            if (score < bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    private double candidateScore(BlockPos candidate, BlockPos goal, EnvironmentRiskMap riskMap, Set<BlockPos> visited) {
        int risk = riskMap == null ? 0 : riskMap.getRiskScore(candidate);
        double distance = goal == null ? 0.0D : candidate.getSquaredDistance(goal);
        double revisitPenalty = visited != null && visited.contains(candidate) ? 50.0D : 0.0D;
        return risk + (distance * 0.1D) + revisitPenalty;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
