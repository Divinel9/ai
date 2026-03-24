package dev.aicompanion.mod.observation.scanner;

import java.util.Map;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

public final class LightLevelAnalyzer {
    public static final int LIGHT_SCAN_RADIUS = 8;
    public static final int DARK_THRESHOLD = 7;
    private static final int RUN_INTERVAL = 10;
    private static final int CACHE_VALID_TICKS = 10;
    private long lastSampleTick = Long.MIN_VALUE;
    private Map<BlockPos, Integer> cachedSample = Map.of();

    public int darkAreaPercent(Map<BlockPos, Integer> levels) {
        if (levels == null || levels.isEmpty()) {
            return 0;
        }
        long dark = levels.values().stream().filter(level -> level != null && level < DARK_THRESHOLD).count();
        return (int) Math.round((dark * 100.0D) / levels.size());
    }

    public Optional<String> emitDarkAreaCode(Map<BlockPos, Integer> levels) {
        int pct = darkAreaPercent(levels);
        if (pct <= 0) {
            return Optional.empty();
        }
        String risk = pct >= 50 ? "high" : (pct >= 20 ? "medium" : "low");
        return Optional.of("observation:dark_area:pct=" + pct + ":mob_spawn_risk=" + risk);
    }

    public Map<BlockPos, Integer> sample(ServerWorld world, BlockPos center, int radius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastSampleTick <= CACHE_VALID_TICKS) {
            return this.cachedSample;
        }
        if (world == null || center == null) {
            return Map.of();
        }
        java.util.Map<BlockPos, Integer> samples = new java.util.LinkedHashMap<>();
        int safeRadius = Math.max(1, radius);
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                BlockPos pos = center.add(dx, 0, dz);
                samples.put(pos.toImmutable(), world.getLightLevel(LightType.BLOCK, pos));
            }
        }
        this.lastSampleTick = tick;
        this.cachedSample = Map.copyOf(samples);
        return this.cachedSample;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 2L, RUN_INTERVAL) == 0L;
    }

    public int darkestLevel(Map<BlockPos, Integer> levels) {
        if (levels == null || levels.isEmpty()) {
            return 15;
        }
        return levels.values().stream()
            .filter(level -> level != null)
            .mapToInt(Integer::intValue)
            .min()
            .orElse(15);
    }

    public int countSpawnablePositions(Map<BlockPos, Integer> levels) {
        if (levels == null || levels.isEmpty()) {
            return 0;
        }
        return (int) levels.values().stream()
            .filter(level -> level != null && level < DARK_THRESHOLD)
            .count();
    }

    public String summarize(Map<BlockPos, Integer> levels) {
        return "observation:light_summary:dark_pct=" + darkAreaPercent(levels)
            + ":spawnable=" + countSpawnablePositions(levels)
            + ":darkest=" + darkestLevel(levels);
    }
}
