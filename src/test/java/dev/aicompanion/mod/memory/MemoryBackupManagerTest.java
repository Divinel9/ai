package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryBackupManagerTest {

    @Test
    void testBackupCreation() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "mine ore", 2, 10L, BlockPos.ORIGIN);
        MemoryBackupManager manager = new MemoryBackupManager();
        NbtCompound root = new NbtCompound();

        manager.createBackup(system, root);

        assertEquals(2, root.getCompound(MemoryBackupManager.BACKUP_NBT_KEY).getInt("backup_version"));
    }

    @Test
    void testBackupRestore() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "mine ore", 2, 10L, BlockPos.ORIGIN);
        MemoryBackupManager manager = new MemoryBackupManager();
        NbtCompound root = new NbtCompound();
        manager.createBackup(system, root);

        MemorySystem restored = manager.restoreFromBackup(root);

        assertEquals(1, restored.snapshot().size());
        assertEquals("mine ore", restored.snapshot().getFirst().summary());
    }
}
