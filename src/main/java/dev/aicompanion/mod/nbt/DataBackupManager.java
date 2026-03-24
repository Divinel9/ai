package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Manages periodic backups of companion NBT data.
 * Keeps the last 3 backups and supports restore on corruption.
 */
public final class DataBackupManager {

    private static final int MAX_BACKUPS = 3;
    private static final long DEFAULT_BACKUP_INTERVAL_MS = 300_000L; // 5 minutes

    private final Deque<NbtCompound> backups = new ArrayDeque<>(MAX_BACKUPS);
    private long lastBackupTimeMs;
    private long backupIntervalMs = DEFAULT_BACKUP_INTERVAL_MS;
    private int totalBackupCount;
    private int restoreCount;

    /**
     * Create a backup of the given data if the interval has elapsed.
     *
     * @return 0 if backup created, 1 if nbt is null, 2 if interval not elapsed
     */
    public int backupIfDue(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastBackupTimeMs < this.backupIntervalMs) {
            return 2;
        }
        return forceBackup(nbt);
    }

    /**
     * Force-create a backup regardless of interval.
     *
     * @return 0 on success, 1 if nbt is null
     */
    public int forceBackup(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        try {
            NbtCompound copy = nbt.copy();
            if (this.backups.size() >= MAX_BACKUPS) {
                this.backups.removeLast();
            }
            this.backups.addFirst(copy);
            this.lastBackupTimeMs = System.currentTimeMillis();
            this.totalBackupCount++;
            AiCompanionMod.LOGGER.debug("DataBackupManager: backup created (total: {})", this.totalBackupCount);
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataBackupManager: backup creation failed", e);
            return 1;
        }
    }

    /**
     * Restore from the most recent backup.
     *
     * @return the backup compound, or null if none available
     */
    public NbtCompound restoreLatest() {
        if (this.backups.isEmpty()) {
            AiCompanionMod.LOGGER.warn("DataBackupManager: no backups available for restore");
            return null;
        }
        try {
            NbtCompound backup = this.backups.peekFirst();
            this.restoreCount++;
            AiCompanionMod.LOGGER.info("DataBackupManager: restoring from backup (restore #{})", this.restoreCount);
            return backup != null ? backup.copy() : null;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataBackupManager: restore failed", e);
            return null;
        }
    }

    /**
     * Restore from a specific backup index (0 = most recent).
     *
     * @return the backup compound, or null if index is invalid
     */
    public NbtCompound restoreByIndex(int index) {
        if (index < 0 || index >= this.backups.size()) {
            return null;
        }
        try {
            int i = 0;
            for (NbtCompound backup : this.backups) {
                if (i == index) {
                    this.restoreCount++;
                    return backup.copy();
                }
                i++;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataBackupManager: restore by index {} failed", index, e);
        }
        return null;
    }

    /**
     * Remove the most recent backup (e.g., if it's also corrupted).
     */
    public void discardLatest() {
        if (!this.backups.isEmpty()) {
            this.backups.removeFirst();
        }
    }

    public void setBackupIntervalMs(long intervalMs) {
        this.backupIntervalMs = Math.max(1000L, intervalMs);
    }

    public int backupCount() {
        return this.backups.size();
    }

    public int totalBackupCount() {
        return this.totalBackupCount;
    }

    public int restoreCount() {
        return this.restoreCount;
    }

    public long lastBackupTimeMs() {
        return this.lastBackupTimeMs;
    }
}
