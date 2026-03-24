package dev.aicompanion.mod.observation.threat;

import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.util.math.BlockPos;

import java.util.List;

public final class SpawnerTracker {
    private static final int DEFAULT_THREAT = 2;
    private final List<SpawnerInfo> trackedSpawners = new CopyOnWriteArrayList<>();

    public Optional<String> detect(String mobType, BlockPos pos) {
        if (mobType == null || mobType.isBlank() || pos == null) {
            return Optional.empty();
        }
        trackSpawner(pos, mobType);
        BlockPos safePos = pos.toImmutable();
        return Optional.of("observation:spawner_found:type=" + mobType
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ());
    }

    public void trackSpawner(BlockPos pos, String mobType) {
        if (pos == null || mobType == null || mobType.isBlank()) {
            return;
        }
        BlockPos immutable = pos.toImmutable();
        for (int index = 0; index < this.trackedSpawners.size(); index++) {
            SpawnerInfo existing = this.trackedSpawners.get(index);
            if (existing.pos().equals(immutable)) {
                this.trackedSpawners.set(index, new SpawnerInfo(immutable, mobType, existing.timesSeen() + 1, existing.disabled()));
                return;
            }
        }
        this.trackedSpawners.add(new SpawnerInfo(immutable, mobType, 1, false));
    }

    public List<SpawnerInfo> getNearbySpawners(BlockPos center, int radius) {
        if (center == null || radius < 0) {
            return List.of();
        }
        return this.trackedSpawners.stream()
            .filter(info -> info.pos().isWithinDistance(center, radius))
            .sorted(java.util.Comparator.comparingDouble(info -> info.pos().getSquaredDistance(center)))
            .toList();
    }

    public int getThreatFromSpawner(String mobType) {
        if (mobType == null) {
            return DEFAULT_THREAT;
        }
        String normalized = mobType.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "blaze", "cave_spider", "silverfish" -> 4;
            case "skeleton", "zombie", "spider" -> 3;
            default -> DEFAULT_THREAT;
        };
    }

    public boolean shouldDisable(String mobType, boolean hasTorches) {
        return hasTorches && getThreatFromSpawner(mobType) >= 3;
    }

    public NearbySpawnerThreat assessNearbyThreat(BlockPos center, int radius, boolean hasTorches) {
        List<SpawnerInfo> nearby = getNearbySpawners(center, radius);
        if (nearby.isEmpty()) {
            return new NearbySpawnerThreat(0, 0, 0, "unknown", center == null ? BlockPos.ORIGIN : center, false);
        }
        int severity = 0;
        int activeCount = 0;
        int highestThreat = Integer.MIN_VALUE;
        String primaryType = "unknown";
        BlockPos nearestPos = nearby.getFirst().pos();
        for (SpawnerInfo info : nearby) {
            int baseThreat = getThreatFromSpawner(info.mobType());
            int contribution = baseThreat * 16 + Math.min(12, info.timesSeen() * 3);
            if (info.disabled()) {
                contribution = (int) Math.round(contribution * 0.35D);
            } else {
                activeCount++;
            }
            severity += contribution;
            if (baseThreat > highestThreat) {
                highestThreat = baseThreat;
                primaryType = info.mobType();
            }
        }
        boolean disableRecommended = activeCount > 0
            && nearby.stream().anyMatch(info -> !info.disabled() && shouldDisable(info.mobType(), hasTorches));
        return new NearbySpawnerThreat(
            nearby.size(),
            activeCount,
            Math.max(0, Math.min(100, severity)),
            primaryType,
            nearestPos,
            disableRecommended
        );
    }

    public String emitThreatCode(NearbySpawnerThreat threat) {
        return emitThreatCode(threat, null, 0, 0.0D);
    }

    public String emitThreatCode(NearbySpawnerThreat threat, BlockPos retreatPos, int pathLength, double pathScore) {
        if (threat == null) {
            return "observation:spawner_threat:count=0:active=0:severity=0:type=unknown:action=ignore:pos=0,0,0:retreat=none:path_len=0:path_score=0.0";
        }
        String action = threat.disableRecommended() ? "disable" : threat.severity() >= 45 ? "avoid" : "observe";
        BlockPos pos = threat.nearestPos();
        String retreat = retreatPos == null ? "none" : retreatPos.getX() + "," + retreatPos.getY() + "," + retreatPos.getZ();
        return "observation:spawner_threat:count=" + threat.count()
            + ":active=" + threat.activeCount()
            + ":severity=" + threat.severity()
            + ":type=" + threat.primaryType()
            + ":action=" + action
            + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ()
            + ":retreat=" + retreat
            + ":path_len=" + Math.max(0, pathLength)
            + ":path_score=" + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, pathScore));
    }

    public void markDisabled(BlockPos pos) {
        if (pos == null) {
            return;
        }
        for (int index = 0; index < this.trackedSpawners.size(); index++) {
            SpawnerInfo info = this.trackedSpawners.get(index);
            if (info.pos().equals(pos)) {
                this.trackedSpawners.set(index, new SpawnerInfo(info.pos(), info.mobType(), info.timesSeen(), true));
            }
        }
    }

    public record SpawnerInfo(BlockPos pos, String mobType, int timesSeen, boolean disabled) {
        public SpawnerInfo {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            mobType = mobType == null || mobType.isBlank() ? "unknown" : mobType;
            timesSeen = Math.max(1, timesSeen);
        }
    }

    public record NearbySpawnerThreat(int count, int activeCount, int severity, String primaryType, BlockPos nearestPos, boolean disableRecommended) {
        public NearbySpawnerThreat {
            count = Math.max(0, count);
            activeCount = Math.max(0, activeCount);
            severity = Math.max(0, Math.min(100, severity));
            primaryType = primaryType == null || primaryType.isBlank() ? "unknown" : primaryType;
            nearestPos = nearestPos == null ? BlockPos.ORIGIN : nearestPos.toImmutable();
        }
    }
}
