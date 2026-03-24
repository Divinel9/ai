package dev.aicompanion.mod.observation.threat;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Box;

public final class ChunkDangerRater {
    public static final int CHUNK_DANGER_HIGH = 60;
    private static final double MOB_DENSITY_WEIGHT = 0.4D;
    private static final double DARK_AREA_WEIGHT = 0.3D;
    private static final double SPAWNER_WEIGHT = 0.3D;
    private static final long CACHE_TTL_TICKS = 400L;
    private final Map<ChunkPos, CacheEntry> cache = new LinkedHashMap<>();

    public int rateChunkDanger(ServerWorld world, ChunkPos chunk) {
        if (world == null || chunk == null) {
            return 0;
        }
        CacheEntry cached = this.cache.get(chunk);
        if (cached != null && world.getTime() - cached.tick() <= CACHE_TTL_TICKS) {
            return cached.rating();
        }
        BlockPos origin = chunk.getStartPos();
        int lowLightBlocks = 0;
        int spawnerScore = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                BlockPos pos = origin.add(x, world.getSeaLevel() - 8, z);
                if (world.getLightLevel(pos) < 7) {
                    lowLightBlocks++;
                }
                if (world.getBlockState(pos).isOf(Blocks.SPAWNER)) {
                    spawnerScore++;
                }
            }
        }
        int hostileCount = world.getEntitiesByClass(HostileEntity.class, new Box(origin).expand(16.0D, 64.0D, 16.0D), HostileEntity::isAlive).size();
        int rating = rateChunkDanger(hostileCount, spawnerScore, lowLightBlocks, origin.getY());
        this.cache.put(chunk, new CacheEntry(rating, world.getTime()));
        return rating;
    }

    static int rateChunkDanger(int hostileCount, int lavaBlocks, int lowLightBlocks, int minY) {
        int hostileScore = (int) Math.round(Math.min(1.0D, hostileCount / 10.0D) * MOB_DENSITY_WEIGHT * 100.0D);
        int lavaScore = (int) Math.round(Math.min(1.0D, lavaBlocks / 4.0D) * SPAWNER_WEIGHT * 100.0D);
        int lightScore = (int) Math.round(Math.min(1.0D, lowLightBlocks / 20.0D) * DARK_AREA_WEIGHT * 100.0D);
        int depthScore = minY < 0 ? 20 : minY < 32 ? 10 : 0;
        return Math.max(0, Math.min(100, hostileScore + lavaScore + lightScore + depthScore));
    }

    public int rateRegionalDanger(Map<ChunkPos, Integer> density, int currentChunkRating, int patrolRisk, int raidSeverity) {
        int hotspotCount = density == null ? 0 : (int) density.values().stream().filter(count -> count != null && count >= 3).count();
        int highestDensity = density == null ? 0 : density.values().stream()
            .filter(count -> count != null)
            .mapToInt(Integer::intValue)
            .max()
            .orElse(0);
        int densityScore = Math.min(35, hotspotCount * 10 + highestDensity * 3);
        int patrolScore = Math.min(20, Math.max(0, patrolRisk) / 5);
        int raidScore = Math.min(25, Math.max(0, raidSeverity) / 4);
        int baseScore = (int) Math.round(Math.max(0, currentChunkRating) * 0.4D);
        return Math.max(0, Math.min(100, baseScore + densityScore + patrolScore + raidScore));
    }

    private record CacheEntry(int rating, long tick) {}
}
