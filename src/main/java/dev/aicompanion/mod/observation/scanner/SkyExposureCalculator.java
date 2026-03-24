package dev.aicompanion.mod.observation.scanner;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class SkyExposureCalculator {
    public static final int EXPOSURE_CHECK_COLUMNS = 9;
    private static final int EXPOSED_CHECKS_REQUIRED = 5;
    private static final int SKY_CHECK_HEIGHT = 64;
    private static final int RUN_INTERVAL = 10;
    private static final int CACHE_VALID_TICKS = 10;
    private long lastExposureTick = Long.MIN_VALUE;
    private BlockPos cachedPos = null;
    private double cachedExposure = 0.0D;

    public float calculateExposure(ServerWorld world, BlockPos pos) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && pos != null && pos.equals(this.cachedPos) && tick - this.lastExposureTick <= CACHE_VALID_TICKS) {
            return (float) this.cachedExposure;
        }
        if (world == null || pos == null) {
            return (float) 0.0D;
        }
        int exposed = 0;
        int checked = 0;
        int radius = EXPOSURE_CHECK_COLUMNS / 2;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                checked++;
                if (world.isSkyVisible(pos.add(x, 0, z))) {
                    exposed++;
                }
            }
        }
        this.lastExposureTick = tick;
        this.cachedPos = pos.toImmutable();
        this.cachedExposure = checked <= 0 ? 0.0D : exposed / (double) checked;
        return (float) this.cachedExposure;
    }

    public int distanceToCover(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        for (int dy = 1; dy <= SKY_CHECK_HEIGHT; dy++) {
            if (world.getBlockState(pos.up(dy)).blocksMovement()) {
                return dy;
            }
        }
        return SKY_CHECK_HEIGHT;
    }

    static float calculateExposureFromColumns(int exposedColumns, int checkedColumns) {
        if (checkedColumns <= 0) {
            return (float) 0.0D;
        }
        return (float) Math.max(0.0D, Math.min(1.0D, exposedColumns / (double) checkedColumns));
    }

    static boolean isCovered(float exposure) {
        return exposure < (float) (EXPOSED_CHECKS_REQUIRED / (double) EXPOSURE_CHECK_COLUMNS);
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 4L, RUN_INTERVAL) == 0L;
    }
}
