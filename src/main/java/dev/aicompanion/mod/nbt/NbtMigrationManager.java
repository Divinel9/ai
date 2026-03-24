package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Handles NBT version migration. Stores a version field in NBT and applies
 * sequential migration functions to bring old data up to the current version.
 */
public final class NbtMigrationManager {
    private static final String VERSION_KEY = "NbtDataVersion";

    private final int currentVersion;
    private final TreeMap<Integer, Consumer<NbtCompound>> migrations = new TreeMap<>();

    public NbtMigrationManager(int currentVersion) {
        this.currentVersion = currentVersion;
    }

    /**
     * Register a migration from {@code fromVersion} to {@code fromVersion + 1}.
     */
    public NbtMigrationManager addMigration(int fromVersion, Consumer<NbtCompound> migration) {
        this.migrations.put(fromVersion, migration);
        return this;
    }

    /**
     * Read the stored version from NBT, defaulting to 0 if absent.
     */
    public int readVersion(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(VERSION_KEY)) {
            return 0;
        }
        return nbt.getInt(VERSION_KEY);
    }

    /**
     * Write the current version to NBT.
     */
    public void writeVersion(NbtCompound nbt) {
        if (nbt != null) {
            nbt.putInt(VERSION_KEY, this.currentVersion);
        }
    }

    /**
     * Apply all necessary migrations to bring NBT data from its stored version
     * to the current version.
     *
     * @return true if any migrations were applied
     */
    public boolean migrate(NbtCompound nbt) {
        if (nbt == null) {
            return false;
        }
        int storedVersion = readVersion(nbt);
        if (storedVersion >= this.currentVersion) {
            return false;
        }

        boolean migrated = false;
        for (Map.Entry<Integer, Consumer<NbtCompound>> entry : this.migrations.entrySet()) {
            int fromVersion = entry.getKey();
            if (fromVersion >= storedVersion && fromVersion < this.currentVersion) {
                AiCompanionMod.LOGGER.info("NbtMigrationManager: applying migration from version {} to {}",
                    fromVersion, fromVersion + 1);
                try {
                    entry.getValue().accept(nbt);
                    migrated = true;
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.error("NbtMigrationManager: migration from version {} failed", fromVersion, e);
                }
            }
        }
        if (migrated) {
            writeVersion(nbt);
        }
        return migrated;
    }

    public int currentVersion() {
        return this.currentVersion;
    }
}
