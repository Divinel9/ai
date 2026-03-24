package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class MobFarmObserver {
    public static final int MOB_FARM_DETECT_RADIUS = 16;
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 10;
    private static final int CACHE_VALID_TICKS = 40;
    private long lastDetectTick = Long.MIN_VALUE;
    private Optional<MobFarmInfo> cachedInfo = Optional.empty();

    public Optional<MobFarmInfo> detectMobFarm(ServerWorld world, BlockPos center, int radius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastDetectTick <= CACHE_VALID_TICKS) {
            return this.cachedInfo;
        }
        if (world == null || center == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, radius);
        int spawners = 0;
        int hoppers = 0;
        int water = 0;
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dy = -safeRadius; dy <= safeRadius; dy++) {
                for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                    BlockState state = world.getBlockState(center.add(dx, dy, dz));
                    if (state.isOf(Blocks.SPAWNER)) {
                        spawners++;
                    } else if (state.isOf(Blocks.HOPPER)) {
                        hoppers++;
                    } else if (state.isOf(Blocks.WATER)) {
                        water++;
                    }
                }
            }
        }
        this.lastDetectTick = tick;
        this.cachedInfo = detectFromCounts(spawners, hoppers, water, center);
        return this.cachedInfo;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    static Optional<MobFarmInfo> detectFromCounts(int spawnerCount, int hopperCount, int waterBlocks, BlockPos center) {
        if (spawnerCount <= 0 || hopperCount <= 0 || waterBlocks <= 0) {
            return Optional.empty();
        }
        return Optional.of(new MobFarmInfo(center, spawnerCount, hopperCount, waterBlocks));
    }

    public record MobFarmInfo(BlockPos center, int spawnerCount, int hopperCount, int waterBlocks) {
        public MobFarmInfo {
            center = center == null ? BlockPos.ORIGIN : center.toImmutable();
            spawnerCount = Math.max(0, spawnerCount);
            hopperCount = Math.max(0, hopperCount);
            waterBlocks = Math.max(0, waterBlocks);
        }
    }
}
