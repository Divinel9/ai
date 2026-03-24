package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class MemoryBackupManager {
    public static final String BACKUP_NBT_KEY = "memory_backup";
    public static final int BACKUP_VERSION = 2;
    public static final int MAX_BACKUP_SLOTS = 3;
    private static final String BACKUP_VERSION_KEY = "backup_version";
    private final List<List<MemoryEvent>> backupSlots = new ArrayList<>();

    public void createBackup(MemorySystem system, NbtCompound nbt) {
        if (system == null || nbt == null) {
            return;
        }
        NbtCompound backup = new NbtCompound();
        backup.putInt(BACKUP_VERSION_KEY, BACKUP_VERSION);
        system.writeFullMemoryNbt(backup);
        nbt.put(BACKUP_NBT_KEY, backup);
    }

    public MemorySystem restoreFromBackup(NbtCompound nbt) {
        MemorySystem restored = new MemorySystem();
        if (nbt == null || !nbt.contains(BACKUP_NBT_KEY)) {
            return restored;
        }
        NbtCompound backup = nbt.getCompound(BACKUP_NBT_KEY);
        if (backup.getInt(BACKUP_VERSION_KEY) >= BACKUP_VERSION || backup.contains("MemoryNbtVersion")) {
            restored.readFullMemoryNbt(backup);
        } else {
            restored.readNbt(backup);
        }
        return restored;
    }

    public Map<String, Object> backup(List<MemoryEvent> memories) {
        List<MemoryEvent> snapshot = memories == null ? List.of() : List.copyOf(memories);
        this.backupSlots.add(0, snapshot);
        while (this.backupSlots.size() > MAX_BACKUP_SLOTS) {
            this.backupSlots.removeLast();
        }
        Map<String, Object> backup = new LinkedHashMap<>();
        backup.put("slot", 0);
        backup.put("size", snapshot.size());
        backup.put("events", snapshot);
        return Map.copyOf(backup);
    }

    public List<MemoryEvent> restore(int slot) {
        if (slot < 0 || slot >= this.backupSlots.size()) {
            return List.of();
        }
        return List.copyOf(this.backupSlots.get(slot));
    }
}
