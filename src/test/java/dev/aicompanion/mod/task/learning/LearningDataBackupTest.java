package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class LearningDataBackupTest {
    @Test
    void testBackupAndRestore() {
        LearningEngine source = new LearningEngine();
        source.successTracker().recordResult("building", true);
        LearningDataBackup backupManager = new LearningDataBackup();

        NbtCompound backup = backupManager.createBackup(source);
        LearningEngine target = new LearningEngine();
        backupManager.restoreBackup(backup, target);

        assertEquals(1, target.successTracker().sampleCount("building"));
        assertEquals(1, backupManager.backupCount());
    }
}
