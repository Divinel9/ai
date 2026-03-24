package dev.aicompanion.mod.observation.scanner;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class RareMobDetector {
    public static final int RARE_MOB_SCAN_RADIUS = 32;
    public static final Set<String> RARE_MOBS = Set.of("enderman", "witch", "evoker", "ravager", "warden");
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 15;
    private static final int CACHE_VALID_TICKS = 40;
    private long lastRareTick = Long.MIN_VALUE / 2;
    private Optional<String> cachedDetection = Optional.empty();

    public boolean isRareMob(String entityId) {
        return entityId != null && RARE_MOBS.contains(entityId.toLowerCase(Locale.ROOT));
    }

    public Optional<String> detect(String entityId, double distance, BlockPos pos) {
        return detect(entityId, distance, pos, 0L);
    }

    public Optional<String> detect(String entityId, double distance, BlockPos pos, long tick) {
        if (!shouldRun(tick) && tick - this.lastRareTick <= CACHE_VALID_TICKS) {
            return this.cachedDetection;
        }
        if (!isRareMob(entityId) || distance > RARE_MOB_SCAN_RADIUS || pos == null) {
            this.lastRareTick = Math.max(0L, tick);
            this.cachedDetection = Optional.empty();
            return Optional.empty();
        }
        BlockPos safePos = pos.toImmutable();
        this.lastRareTick = Math.max(0L, tick);
        this.cachedDetection = Optional.of("observation:rare_mob:type=" + entityId.toLowerCase(Locale.ROOT)
            + ":distance=" + String.format(Locale.ROOT, "%.1f", Math.max(0.0D, distance))
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ());
        return this.cachedDetection;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
