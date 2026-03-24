package dev.aicompanion.mod.observation.hazard;

import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class FireDetector {
    public static final int FIRE_SCAN_RADIUS = 8;
    public static final int FIRE_ALERT_THRESHOLD = 3;
    private static final int RUN_INTERVAL = 5;
    private static final int CACHE_VALID_TICKS = 5;
    private long lastScanTick = Long.MIN_VALUE;
    private Optional<FireReport> cachedReport = Optional.empty();

    public Optional<FireReport> detect(ServerWorld world, BlockPos center) {
        return detect(world, center, world == null ? 0L : world.getTime());
    }

    public Optional<FireReport> detect(ServerWorld world, BlockPos center, long tick) {
        if (!shouldRun(tick) && tick - this.lastScanTick <= CACHE_VALID_TICKS) {
            return this.cachedReport;
        }
        if (world == null || center == null) {
            return Optional.empty();
        }
        int count = 0;
        BlockPos nearest = null;
        double nearestDistanceSq = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.iterate(center.add(-FIRE_SCAN_RADIUS, -2, -FIRE_SCAN_RADIUS),
            center.add(FIRE_SCAN_RADIUS, 2, FIRE_SCAN_RADIUS))) {
            BlockState state = world.getBlockState(pos);
            if (!(state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE))) {
                continue;
            }
            count++;
            double distanceSq = center.getSquaredDistance(pos);
            if (distanceSq < nearestDistanceSq) {
                nearestDistanceSq = distanceSq;
                nearest = pos.toImmutable();
            }
        }
        if (count < FIRE_ALERT_THRESHOLD || nearest == null) {
            this.lastScanTick = Math.max(0L, tick);
            this.cachedReport = Optional.empty();
            return Optional.empty();
        }
        this.lastScanTick = Math.max(0L, tick);
        this.cachedReport = Optional.of(new FireReport(count, nearest));
        return this.cachedReport;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 2L, RUN_INTERVAL) == 0L;
    }

    public String emitCode(int count, BlockPos nearest) {
        BlockPos safePos = nearest == null ? BlockPos.ORIGIN : nearest.toImmutable();
        return "observation:fire_detected:count=" + Math.max(0, count)
            + ":nearest=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ();
    }

    public record FireReport(int count, BlockPos nearest) {
    }
}
