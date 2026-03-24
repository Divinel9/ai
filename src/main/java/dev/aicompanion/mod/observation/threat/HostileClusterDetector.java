package dev.aicompanion.mod.observation.threat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class HostileClusterDetector {
    public static final int CLUSTER_SCAN_RADIUS = 24;
    public static final int CLUSTER_MIN_COUNT = 3;
    public static final double CLUSTER_RADIUS = 8.0D;
    public static final double THREAT_DISTANCE_DIVISOR = 10.0D;
    public static final int MAX_CLUSTERS = 5;
    private static final int RUN_INTERVAL = 5;
    private static final int CACHE_VALID_TICKS = 5;
    private static final double SAFE_DEFAULT_THREAT = 0.0D;
    private long lastScanTick = Long.MIN_VALUE / 2;
    private Optional<String> cachedDetection = Optional.empty();

    public Optional<String> detect(List<BlockPos> hostilePositions) {
        return detect(hostilePositions, 0L);
    }

    public Optional<String> detect(List<BlockPos> hostilePositions, long tick) {
        if (!shouldRun(tick) && tick - this.lastScanTick <= CACHE_VALID_TICKS) {
            return this.cachedDetection;
        }
        if (hostilePositions == null || hostilePositions.size() < CLUSTER_MIN_COUNT) {
            this.lastScanTick = Math.max(0L, tick);
            this.cachedDetection = Optional.empty();
            return Optional.empty();
        }
        try {
            List<Cluster> clusters = analyzeClusters(hostilePositions, null);
            if (clusters.isEmpty()) {
                this.lastScanTick = Math.max(0L, tick);
                this.cachedDetection = Optional.empty();
                return Optional.empty();
            }
            Cluster primary = clusters.get(0);
            BlockPos center = primary.center();
            this.lastScanTick = Math.max(0L, tick);
            this.cachedDetection = Optional.of("observation:hostile_cluster:count=" + primary.memberCount()
                + ":center=" + center.getX() + "," + center.getY() + "," + center.getZ());
            return this.cachedDetection;
        } catch (ClassCastException | NullPointerException exception) {
            this.lastScanTick = Math.max(0L, tick);
            this.cachedDetection = Optional.empty();
            return Optional.empty();
        }
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 3L, RUN_INTERVAL) == 0L;
    }

    public double getClusterDensity(List<BlockPos> positions) {
        List<Cluster> clusters = analyzeClusters(positions, null);
        if (clusters.isEmpty()) {
            return 0.0D;
        }
        Cluster cluster = clusters.getFirst();
        return cluster.memberCount() / Math.max(1.0D, cluster.spread());
    }

    public double safeThreatScore(List<BlockPos> positions, BlockPos observer) {
        try {
            return analyzeClusters(positions, observer).stream()
                .mapToDouble(Cluster::threatScore)
                .max()
                .orElse(SAFE_DEFAULT_THREAT);
        } catch (RuntimeException exception) {
            return SAFE_DEFAULT_THREAT;
        }
    }

    public String getClusterThreatLevel(int count, double spread) {
        if (count >= 6 && spread <= 4.0D) {
            return "HIGH";
        }
        if (count >= CLUSTER_MIN_COUNT && spread <= 8.0D) {
            return "MEDIUM";
        }
        return "LOW";
    }

    public boolean shouldAvoidCluster(int count, double health) {
        return count >= 5 || (count >= CLUSTER_MIN_COUNT && health < 10.0D);
    }

    public List<Cluster> analyzeClusters(List<BlockPos> hostilePositions, BlockPos observer) {
        if (hostilePositions == null || hostilePositions.size() < CLUSTER_MIN_COUNT) {
            return List.of();
        }
        List<BlockPos> positions = hostilePositions.stream()
            .filter(pos -> pos != null)
            .map(BlockPos::toImmutable)
            .distinct()
            .toList();
        if (positions.size() < CLUSTER_MIN_COUNT) {
            return List.of();
        }
        List<Cluster> clusters = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        for (BlockPos origin : positions) {
            if (!visited.add(origin)) {
                continue;
            }
            List<BlockPos> members = new ArrayList<>();
            List<BlockPos> frontier = new ArrayList<>();
            frontier.add(origin);
            for (int index = 0; index < frontier.size(); index++) {
                BlockPos current = frontier.get(index);
                members.add(current);
                for (BlockPos candidate : positions) {
                    if (visited.contains(candidate) || !current.isWithinDistance(candidate, CLUSTER_RADIUS)) {
                        continue;
                    }
                    visited.add(candidate);
                    frontier.add(candidate);
                }
            }
            if (members.size() < CLUSTER_MIN_COUNT) {
                continue;
            }
            clusters.add(toCluster(members, observer));
        }
        clusters.sort(Comparator.comparingDouble(Cluster::threatScore).reversed().thenComparing(Comparator.comparingInt(Cluster::memberCount).reversed()));
        return List.copyOf(clusters.subList(0, Math.min(MAX_CLUSTERS, clusters.size())));
    }

    private static Cluster toCluster(List<BlockPos> members, BlockPos observer) {
        double avgX = members.stream().mapToDouble(BlockPos::getX).average().orElse(0.0D);
        double avgY = members.stream().mapToDouble(BlockPos::getY).average().orElse(0.0D);
        double avgZ = members.stream().mapToDouble(BlockPos::getZ).average().orElse(0.0D);
        BlockPos center = BlockPos.ofFloored(avgX, avgY, avgZ);
        double spread = members.stream()
            .mapToDouble(pos -> Math.sqrt(pos.getSquaredDistance(center)))
            .average()
            .orElse(0.0D);
        double distance = observer == null ? 0.0D : Math.sqrt(observer.getSquaredDistance(center));
        double distanceFactor = observer == null ? 1.0D : Math.max(1.0D, distance / THREAT_DISTANCE_DIVISOR);
        double threatScore = (members.size() / Math.max(1.0D, spread)) / distanceFactor;
        return new Cluster(List.copyOf(members), center, spread, threatScore);
    }

    public record Cluster(List<BlockPos> members, BlockPos center, double spread, double threatScore) {
        public Cluster {
            members = members == null ? List.of() : List.copyOf(members);
            center = center == null ? BlockPos.ORIGIN : center.toImmutable();
            spread = Math.max(0.0D, spread);
            threatScore = Math.max(0.0D, threatScore);
        }

        public int memberCount() {
            return this.members.size();
        }
    }
}
