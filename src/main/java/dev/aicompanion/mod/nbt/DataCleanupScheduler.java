package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.ArrayList;
import java.util.List;

/**
 * Schedules periodic data cleanup to remove expired entries,
 * compact storage, and report space savings.
 */
public final class DataCleanupScheduler {

    private static final long DEFAULT_CLEANUP_INTERVAL_TICKS = 12000L; // 10 minutes at 20 tps
    private static final String TIMESTAMP_SUFFIX = "_Timestamp";
    private static final long DEFAULT_EXPIRY_AGE_TICKS = 1_728_000L; // ~24 real hours

    private long cleanupIntervalTicks = DEFAULT_CLEANUP_INTERVAL_TICKS;
    private long expiryAgeTicks = DEFAULT_EXPIRY_AGE_TICKS;
    private long lastCleanupTick;
    private int totalKeysRemoved;
    private long totalBytesSaved;

    /**
     * Check if cleanup is due and perform it if so.
     *
     * @return 0 if cleanup ran, 1 if not due, 2 on error
     */
    public int tickCleanup(NbtCompound nbt, long currentGameTick) {
        if (nbt == null) {
            return 2;
        }
        if (currentGameTick - this.lastCleanupTick < this.cleanupIntervalTicks) {
            return 1;
        }
        return forceCleanup(nbt, currentGameTick);
    }

    /**
     * Force a cleanup regardless of interval.
     *
     * @return 0 on success, 2 on error
     */
    public int forceCleanup(NbtCompound nbt, long currentGameTick) {
        if (nbt == null) {
            return 2;
        }
        try {
            int sizeBefore = DataCompressionHelper.estimateSize(nbt);
            int removed = removeExpiredEntries(nbt, currentGameTick);
            removed += removeEmptySections(nbt);
            int sizeAfter = DataCompressionHelper.estimateSize(nbt);

            this.totalKeysRemoved += removed;
            long saved = Math.max(0, sizeBefore - sizeAfter);
            this.totalBytesSaved += saved;
            this.lastCleanupTick = currentGameTick;

            if (removed > 0) {
                AiCompanionMod.LOGGER.debug("DataCleanupScheduler: removed {} keys, saved ~{} bytes",
                    removed, saved);
            }
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataCleanupScheduler: cleanup failed", e);
            return 2;
        }
    }

    /**
     * Remove entries whose timestamp is older than the expiry threshold.
     */
    private int removeExpiredEntries(NbtCompound nbt, long currentGameTick) {
        List<String> toRemove = new ArrayList<>();
        for (String key : nbt.getKeys()) {
            if (key.endsWith(TIMESTAMP_SUFFIX)) {
                try {
                    long timestamp = nbt.getLong(key);
                    if (currentGameTick - timestamp > this.expiryAgeTicks) {
                        toRemove.add(key);
                        String dataKey = key.substring(0, key.length() - TIMESTAMP_SUFFIX.length());
                        if (nbt.contains(dataKey)) {
                            toRemove.add(dataKey);
                        }
                    }
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.debug("[DataCleanupScheduler] Swallowed exception", e); // skip malformed timestamp
                }
            }
        }
        for (String key : toRemove) {
            nbt.remove(key);
        }
        return toRemove.size();
    }

    /**
     * Remove compound entries that have no keys.
     */
    private int removeEmptySections(NbtCompound nbt) {
        List<String> emptyKeys = new ArrayList<>();
        for (String key : nbt.getKeys()) {
            try {
                if (nbt.contains(key) && nbt.get(key) instanceof net.minecraft.nbt.NbtCompound) {
                    NbtCompound sub = nbt.getCompound(key);
                    if (sub.getKeys().isEmpty()) {
                        emptyKeys.add(key);
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[DataCleanupScheduler] Swallowed exception", e); // skip
            }
        }
        for (String key : emptyKeys) {
            nbt.remove(key);
        }
        return emptyKeys.size();
    }

    public void setCleanupIntervalTicks(long ticks) {
        this.cleanupIntervalTicks = Math.max(200L, ticks);
    }

    public void setExpiryAgeTicks(long ticks) {
        this.expiryAgeTicks = Math.max(1200L, ticks);
    }

    public int totalKeysRemoved() {
        return this.totalKeysRemoved;
    }

    public long totalBytesSaved() {
        return this.totalBytesSaved;
    }

    public long lastCleanupTick() {
        return this.lastCleanupTick;
    }
}
