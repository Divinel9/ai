package dev.aicompanion.mod.observation.threat;

import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class WardenProximityAlert {
    public static final int WARDEN_DANGER_RADIUS = 24;
    private static final int RUN_INTERVAL = 5;
    private static final int CACHE_VALID_TICKS = 5;
    private long lastScanTick = Long.MIN_VALUE;
    private Optional<WardenAlert> cachedAlert = Optional.empty();

    public Optional<WardenAlert> checkWardenProximity(ServerWorld world, BlockPos pos, int radius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastScanTick <= CACHE_VALID_TICKS) {
            return this.cachedAlert;
        }
        if (world == null || pos == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, radius);
        int signalBlocks = 0;
        int shriekers = 0;
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dy = -safeRadius; dy <= safeRadius; dy++) {
                for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                    BlockState state = world.getBlockState(pos.add(dx, dy, dz));
                    if (state.isOf(Blocks.SCULK_SENSOR)) {
                        signalBlocks++;
                    } else if (state.isOf(Blocks.SCULK_SHRIEKER)) {
                        shriekers++;
                    }
                }
            }
        }
        Optional<WardenAlert> signal = detectWardenSignal(signalBlocks, shriekers, pos);
        if (signal.isPresent()) {
            this.lastScanTick = Math.max(0L, tick);
            this.cachedAlert = signal;
            return signal;
        }
        Entity nearestWarden = world.getOtherEntities(null, new Box(pos).expand(safeRadius), this::isWarden).stream()
            .min(java.util.Comparator.comparingDouble(entity -> entity.getBlockPos().getSquaredDistance(pos)))
            .orElse(null);
        if (nearestWarden == null) {
            this.lastScanTick = Math.max(0L, tick);
            this.cachedAlert = Optional.empty();
            return Optional.empty();
        }
        int distance = (int) Math.round(Math.sqrt(nearestWarden.getBlockPos().getSquaredDistance(pos)));
        this.lastScanTick = Math.max(0L, tick);
        this.cachedAlert = Optional.of(new WardenAlert(
            nearestWarden.getBlockPos().toImmutable(),
            signalBlocks,
            shriekers,
            distance <= WARDEN_DANGER_RADIUS,
            distance
        ));
        return this.cachedAlert;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 4L, RUN_INTERVAL) == 0L;
    }

    static Optional<WardenAlert> detectWardenSignal(int sensors, int shriekers, BlockPos pos) {
        if (sensors <= 0 && shriekers <= 0) {
            return Optional.empty();
        }
        return Optional.of(new WardenAlert(pos, sensors, shriekers, shriekers > 0, -1));
    }

    public int severityScore(WardenAlert alert) {
        if (alert == null) {
            return 0;
        }
        int score = Math.min(36, alert.sensors() * 9)
            + Math.min(44, alert.shriekers() * 22);
        if (alert.imminent()) {
            score += 20;
        }
        if (alert.distance() >= 0) {
            score += Math.max(0, 28 - alert.distance());
        }
        return Math.max(0, Math.min(100, score));
    }

    public String emitAlertCode(WardenAlert alert) {
        return emitAlertCode(alert, null, 0, 0.0D);
    }

    public String emitAlertCode(WardenAlert alert, BlockPos retreatPos, int pathLength, double pathScore) {
        int severity = severityScore(alert);
        String level = severity >= 80 ? "critical" : severity >= 45 ? "warning" : "watch";
        int distance = alert == null ? -1 : alert.distance();
        String retreat = retreatPos == null ? "none" : retreatPos.getX() + "," + retreatPos.getY() + "," + retreatPos.getZ();
        return "observation:warden_alert:level=" + level
            + ":severity=" + severity
            + ":sensors=" + (alert == null ? 0 : alert.sensors())
            + ":shriekers=" + (alert == null ? 0 : alert.shriekers())
            + ":distance=" + Math.max(-1, distance)
            + ":retreat=" + retreat
            + ":path_len=" + Math.max(0, pathLength)
            + ":path_score=" + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, pathScore));
    }

    public record WardenAlert(BlockPos center, int sensors, int shriekers, boolean imminent, int distance) {
        public WardenAlert {
            center = center == null ? BlockPos.ORIGIN : center.toImmutable();
            sensors = Math.max(0, sensors);
            shriekers = Math.max(0, shriekers);
            distance = Math.max(-1, distance);
        }
    }

    private boolean isWarden(Entity entity) {
        return entity != null
            && entity.isAlive()
            && Registries.ENTITY_TYPE.getId(entity.getType()).getPath().contains("warden");
    }
}
