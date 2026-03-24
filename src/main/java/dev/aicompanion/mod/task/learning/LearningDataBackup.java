package dev.aicompanion.mod.task.learning;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.nbt.NbtCompound;

public final class LearningDataBackup {
    public static final int BACKUP_MAX_COUNT = 3;
    private static final String BACKUP_VERSION_KEY = "BackupVersion";
    private static final String PAYLOAD_KEY = "Payload";
    private final Deque<NbtCompound> backups = new ArrayDeque<>();
    private final NbtLearningSerializer serializer = new NbtLearningSerializer();

    public NbtCompound createBackup(LearningEngine engine) {
        NbtCompound backup = new NbtCompound();
        backup.putInt(BACKUP_VERSION_KEY, BACKUP_MAX_COUNT);
        backup.put(PAYLOAD_KEY, serializer.serialize(engine));
        this.backups.addLast(backup.copy());
        while (this.backups.size() > BACKUP_MAX_COUNT) {
            this.backups.removeFirst();
        }
        return backup;
    }

    public void restoreBackup(NbtCompound backup, LearningEngine engine) {
        if (backup == null || engine == null) {
            return;
        }
        serializer.deserialize(backup.getCompound(PAYLOAD_KEY), engine);
    }

    public int backupCount() {
        return this.backups.size();
    }
}
