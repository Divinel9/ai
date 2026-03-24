package dev.aicompanion.mod.observation.threat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;

public final class HostilePatrolAnalyzer {
    public static final int PATROL_OBSERVATION_TICKS = 200;
    private static final int MIN_LOOP_POINTS = 3;
    private static final int TRACKING_HISTORY_SIZE = 50;
    private static final int INTERCEPT_LOOKAHEAD_TICKS = 40;
    private final Map<UUID, List<BlockPos>> history = new LinkedHashMap<>();

    public List<PatrolRoute> analyzePatrols(List<HostileEntity> hostiles, int observationTicks) {
        if (hostiles == null || hostiles.isEmpty()) {
            return List.of();
        }
        for (HostileEntity hostile : hostiles) {
            if (hostile == null || !hostile.isAlive()) {
                continue;
            }
            this.history.computeIfAbsent(hostile.getUuid(), ignored -> new ArrayList<>())
                .add(hostile.getBlockPos().toImmutable());
            trimHistory(this.history.get(hostile.getUuid()));
        }
        return analyzePatrolSamples(this.history, observationTicks);
    }

    static List<PatrolRoute> analyzePatrolSamples(Map<UUID, List<BlockPos>> traces, int observationTicks) {
        if (traces == null || traces.isEmpty()) {
            return List.of();
        }
        int safeTicks = Math.max(1, observationTicks);
        List<PatrolRoute> routes = new ArrayList<>();
        for (Map.Entry<UUID, List<BlockPos>> entry : traces.entrySet()) {
            List<BlockPos> points = sanitize(entry.getValue());
            if (points.size() < MIN_LOOP_POINTS) {
                continue;
            }
            BlockPos first = points.getFirst();
            BlockPos last = points.getLast();
            boolean looping = first.isWithinDistance(last, 2.0D);
            int routeLength = estimateRouteLength(points);
            if (looping || routeLength >= safeTicks / 40) {
                routes.add(new PatrolRoute(entry.getKey(), points, routeLength, looping));
            }
        }
        return List.copyOf(routes);
    }

    private static List<BlockPos> sanitize(List<BlockPos> points) {
        if (points == null || points.isEmpty()) {
            return List.of();
        }
        List<BlockPos> sanitized = new ArrayList<>();
        for (BlockPos point : points) {
            if (point != null && (sanitized.isEmpty() || !sanitized.getLast().equals(point))) {
                sanitized.add(point.toImmutable());
            }
        }
        return sanitized;
    }

    private static int estimateRouteLength(List<BlockPos> points) {
        int distance = 0;
        for (int index = 1; index < points.size(); index++) {
            distance += points.get(index - 1).getManhattanDistance(points.get(index));
        }
        return distance;
    }

    public List<BlockPos> forecastIntersections(List<PatrolRoute> routes, BlockPos target) {
        if (routes == null || routes.isEmpty() || target == null) {
            return List.of();
        }
        List<BlockPos> intersections = new ArrayList<>();
        for (PatrolRoute route : routes) {
            List<BlockPos> waypoints = route.waypoints();
            for (int index = 0; index < Math.min(waypoints.size(), INTERCEPT_LOOKAHEAD_TICKS); index++) {
                BlockPos waypoint = waypoints.get(index);
                if (waypoint != null && waypoint.isWithinDistance(target, 4.0D)) {
                    intersections.add(waypoint.toImmutable());
                    break;
                }
            }
        }
        return List.copyOf(intersections);
    }

    public int patrolRiskScore(List<PatrolRoute> routes, BlockPos target) {
        if (routes == null || routes.isEmpty() || target == null) {
            return 0;
        }
        int loopingRoutes = (int) routes.stream().filter(PatrolRoute::looping).count();
        int intersections = forecastIntersections(routes, target).size();
        int longestRoute = routes.stream().mapToInt(PatrolRoute::routeLength).max().orElse(0);
        int waypointPressure = (int) routes.stream().mapToLong(route -> route.waypoints().size()).sum();
        int score = intersections * 30
            + loopingRoutes * 12
            + Math.min(24, longestRoute)
            + Math.min(16, waypointPressure);
        return Math.max(0, Math.min(100, score));
    }

    private static void trimHistory(List<BlockPos> points) {
        if (points == null) {
            return;
        }
        while (points.size() > TRACKING_HISTORY_SIZE) {
            points.removeFirst();
        }
    }

    public record PatrolRoute(UUID hostileId, List<BlockPos> waypoints, int routeLength, boolean looping) {
        public PatrolRoute {
            hostileId = hostileId == null ? new UUID(0L, 0L) : hostileId;
            waypoints = waypoints == null ? List.of() : List.copyOf(waypoints);
            routeLength = Math.max(0, routeLength);
        }
    }
}
