package dev.aicompanion.mod.observation.threat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;

public final class MobSpawnDensityTracker {
    public static final int DENSITY_CHUNK_RADIUS = 4;
    public static final int HOTSPOT_DENSITY_THRESHOLD = 3;
    private final Map<String, Integer> biomeSamples = new LinkedHashMap<>();
    private static final int RUN_INTERVAL = 10;
    private static final int OFFSET = 7;
    private long lastDensityTick = Long.MIN_VALUE;
    private Map<ChunkPos, Integer> cachedDensity = Map.of();

    public Map<ChunkPos, Integer> trackDensity(ServerWorld world, BlockPos center, int chunkRadius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastDensityTick <= RUN_INTERVAL) {
            return this.cachedDensity;
        }
        if (world == null || center == null) {
            return Map.of();
        }
        int safeChunkRadius = Math.max(0, chunkRadius);
        double blockRadius = (safeChunkRadius + 1) * 16.0D;
        List<HostileEntity> hostiles = world.getEntitiesByClass(
            HostileEntity.class,
            new Box(center).expand(blockRadius),
            hostile -> hostile != null && hostile.isAlive()
        );
        this.lastDensityTick = tick;
        this.cachedDensity = trackDensityFromHostiles(hostiles);
        return this.cachedDensity;
    }

    static Map<ChunkPos, Integer> trackDensityFromHostiles(List<? extends HostileEntity> hostiles) {
        Map<ChunkPos, Integer> density = new LinkedHashMap<>();
        if (hostiles == null) {
            return density;
        }
        for (HostileEntity hostile : hostiles) {
            if (hostile == null) {
                continue;
            }
            density.merge(new ChunkPos(hostile.getBlockPos()), 1, Integer::sum);
        }
        return Map.copyOf(density);
    }

    static Map<ChunkPos, Integer> trackDensityFromPositions(List<BlockPos> hostilePositions) {
        Map<ChunkPos, Integer> density = new LinkedHashMap<>();
        if (hostilePositions == null) {
            return density;
        }
        for (BlockPos hostilePos : hostilePositions) {
            if (hostilePos == null) {
                continue;
            }
            density.merge(new ChunkPos(hostilePos), 1, Integer::sum);
        }
        return Map.copyOf(density);
    }

    public void recordSample(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return;
        }
        String biomeId = world.getBiome(center).getKey().map(key -> key.getValue().getPath()).orElse("unknown");
        int hostileCount = world.getEntitiesByClass(HostileEntity.class, new Box(center).expand(24.0D), HostileEntity::isAlive).size();
        this.biomeSamples.merge(biomeId, hostileCount, Integer::sum);
    }

    public String highestRiskBiome() {
        return this.biomeSamples.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("unknown");
    }

    public int hotspotCount(Map<ChunkPos, Integer> density) {
        return hotspotCount(density, HOTSPOT_DENSITY_THRESHOLD);
    }

    public int hotspotCount(Map<ChunkPos, Integer> density, int threshold) {
        if (density == null || density.isEmpty()) {
            return 0;
        }
        int safeThreshold = Math.max(1, threshold);
        return (int) density.values().stream().filter(count -> count != null && count >= safeThreshold).count();
    }

    public double averageDensity(Map<ChunkPos, Integer> density) {
        if (density == null || density.isEmpty()) {
            return 0.0D;
        }
        return density.values().stream()
            .filter(count -> count != null)
            .mapToInt(Integer::intValue)
            .average()
            .orElse(0.0D);
    }

    public int highestDensity(Map<ChunkPos, Integer> density) {
        if (density == null || density.isEmpty()) {
            return 0;
        }
        return density.values().stream()
            .filter(count -> count != null)
            .mapToInt(Integer::intValue)
            .max()
            .orElse(0);
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
