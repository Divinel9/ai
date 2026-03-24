package dev.aicompanion.mod.memory.migration;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class MemoryMigrator {
    public static final int CURRENT_MEMORY_VERSION = 2;
    private static final String VERSION_KEY = "MemoryVersion";

    public MemoryMigrator() {}

    public static NbtCompound migrate(NbtCompound oldData, int fromVersion, int toVersion) {
        NbtCompound migrated = oldData == null ? new NbtCompound() : oldData.copy();
        if (fromVersion < 2 && toVersion >= 2) {
            migrated.putInt(VERSION_KEY, CURRENT_MEMORY_VERSION);
        }
        return migrated;
    }

    public Map<String, Object> migrate(int fromVersion, int toVersion, Map<String, Object> data) {
        Map<String, Object> migrated = new LinkedHashMap<>();
        if (data != null) {
            migrated.putAll(data);
        }
        if (needsMigration(fromVersion, toVersion)) {
            migrated.putIfAbsent("schemaVersion", toVersion);
            migrated.putIfAbsent("events", java.util.List.of());
        }
        return Map.copyOf(migrated);
    }

    public boolean needsMigration(int currentVersion, int targetVersion) {
        return currentVersion < targetVersion;
    }

    public int getLatestVersion() {
        return CURRENT_MEMORY_VERSION;
    }
}
