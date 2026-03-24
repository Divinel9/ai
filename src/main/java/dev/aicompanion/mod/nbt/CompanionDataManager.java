package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Central data management for companion NBT save/load operations.
 * Coordinates version tracking and auto-backup before each save.
 */
public final class CompanionDataManager {

    private static final String VERSION_KEY = "CompanionDataVersion";
    private static final int CURRENT_VERSION = 3;

    private final Map<String, Function<NbtCompound, NbtCompound>> loaders = new LinkedHashMap<>();
    private final Map<String, Consumer<NbtCompound>> savers = new LinkedHashMap<>();
    private NbtCompound lastBackup;
    private long lastSaveTimeMs;
    private int saveCount;
    private int loadCount;

    /**
     * Register a subsystem loader that reads from a named NBT section.
     */
    public void registerLoader(String section, Function<NbtCompound, NbtCompound> loader) {
        if (section != null && loader != null) {
            this.loaders.put(section, loader);
        }
    }

    /**
     * Register a subsystem saver that writes to a named NBT section.
     */
    public void registerSaver(String section, Consumer<NbtCompound> saver) {
        if (section != null && saver != null) {
            this.savers.put(section, saver);
        }
    }

    /**
     * Load all registered subsystems from the given compound.
     *
     * @return 0 on success, 1 if nbt is null, 2 on partial failure
     */
    public int loadAll(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        this.loadCount++;
        boolean anyFailure = false;
        for (Map.Entry<String, Function<NbtCompound, NbtCompound>> entry : this.loaders.entrySet()) {
            try {
                NbtCompound section = SafeNbtReader.getCompoundOrEmpty(nbt, entry.getKey());
                entry.getValue().apply(section);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.error("CompanionDataManager: failed to load section '{}'", entry.getKey(), e);
                anyFailure = true;
            }
        }
        return anyFailure ? 2 : 0;
    }

    /**
     * Save all registered subsystems into the given compound.
     * Creates a backup of current state before writing.
     *
     * @return 0 on success, 1 if nbt is null, 2 on partial failure
     */
    public int saveAll(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        try {
            this.lastBackup = nbt.copy();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("CompanionDataManager: backup before save failed", e);
        }

        this.saveCount++;
        this.lastSaveTimeMs = System.currentTimeMillis();
        boolean anyFailure = false;

        nbt.putInt(VERSION_KEY, CURRENT_VERSION);

        for (Map.Entry<String, Consumer<NbtCompound>> entry : this.savers.entrySet()) {
            try {
                NbtCompound section = new NbtCompound();
                entry.getValue().accept(section);
                nbt.put(entry.getKey(), section);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.error("CompanionDataManager: failed to save section '{}'", entry.getKey(), e);
                anyFailure = true;
            }
        }
        return anyFailure ? 2 : 0;
    }

    /**
     * Restore data from the last automatic backup.
     *
     * @return the backup compound, or null if no backup exists
     */
    public NbtCompound restoreFromBackup() {
        if (this.lastBackup == null) {
            AiCompanionMod.LOGGER.warn("CompanionDataManager: no backup available for restore");
            return null;
        }
        return this.lastBackup.copy();
    }

    /**
     * Read the data version stored in the given compound.
     */
    public int readVersion(NbtCompound nbt) {
        return SafeNbtReader.getIntOrDefault(nbt, VERSION_KEY, 0);
    }

    public int currentVersion() {
        return CURRENT_VERSION;
    }

    public long lastSaveTimeMs() {
        return this.lastSaveTimeMs;
    }

    public int saveCount() {
        return this.saveCount;
    }

    public int loadCount() {
        return this.loadCount;
    }

    public boolean hasBackup() {
        return this.lastBackup != null;
    }
}
