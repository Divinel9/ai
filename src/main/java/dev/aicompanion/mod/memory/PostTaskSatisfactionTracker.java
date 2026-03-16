package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class PostTaskSatisfactionTracker {
    private static final String ENTRIES_KEY = "Entries";
    private static final String TASK_KEY = "Task";
    private static final String COMPLETED_AT_KEY = "CompletedAt";
    private static final String SUCCESS_KEY = "Success";
    private static final String SILENT_APPROVAL_RECORDED_KEY = "SilentApprovalRecorded";
    private static final int MAX_ENTRIES = 8;

    private final List<CompletedTaskRecord> entries = new ArrayList<>();

    public void recordCompletedTask(CompanionTask task, boolean success, long gameTime) {
        if (task == null) {
            return;
        }
        this.entries.add(new CompletedTaskRecord(task, gameTime, success, false));
        prune();
    }

    public Optional<CompanionTask> findRecentSuccessfulTask(String feedbackKey, long gameTime, long windowTicks) {
        if (feedbackKey == null || feedbackKey.isBlank()) {
            return Optional.empty();
        }
        return this.entries.stream()
            .filter(CompletedTaskRecord::success)
            .filter(entry -> gameTime - entry.completedAtGameTime() <= Math.max(1L, windowTicks))
            .sorted(Comparator.comparingLong(CompletedTaskRecord::completedAtGameTime).reversed())
            .filter(entry -> feedbackKey.equals(PlayerFeedbackLearning.feedbackKeyFor(entry.task())))
            .map(CompletedTaskRecord::task)
            .findFirst();
    }

    public Optional<CompanionTask> findSilentApprovalCandidate(long lastPlayerCommandTick, long gameTime, long quietTicks) {
        return this.entries.stream()
            .filter(CompletedTaskRecord::success)
            .filter(entry -> !entry.silentApprovalRecorded())
            .filter(entry -> gameTime - entry.completedAtGameTime() >= Math.max(1L, quietTicks))
            .filter(entry -> lastPlayerCommandTick <= entry.completedAtGameTime())
            .sorted(Comparator.comparingLong(CompletedTaskRecord::completedAtGameTime).reversed())
            .map(CompletedTaskRecord::task)
            .findFirst();
    }

    public void markSilentApprovalRecorded(CompanionTask task, long gameTime) {
        if (task == null) {
            return;
        }
        for (int i = 0; i < this.entries.size(); i++) {
            CompletedTaskRecord entry = this.entries.get(i);
            if (!entry.task().id().equals(task.id())) {
                continue;
            }
            this.entries.set(i, entry.withSilentApprovalRecorded());
            break;
        }
        prune();
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (CompletedTaskRecord entry : this.entries) {
            NbtCompound record = new NbtCompound();
            record.put(TASK_KEY, entry.task().toNbt());
            record.putLong(COMPLETED_AT_KEY, entry.completedAtGameTime());
            record.putBoolean(SUCCESS_KEY, entry.success());
            record.putBoolean(SILENT_APPROVAL_RECORDED_KEY, entry.silentApprovalRecorded());
            list.add(record);
        }
        nbt.put(ENTRIES_KEY, list);
    }

    public void readNbt(NbtCompound nbt) {
        this.entries.clear();
        NbtList list = nbt.getList(ENTRIES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            NbtCompound record = (NbtCompound) element;
            this.entries.add(new CompletedTaskRecord(
                CompanionTask.fromNbt(record.getCompound(TASK_KEY)),
                record.getLong(COMPLETED_AT_KEY),
                record.getBoolean(SUCCESS_KEY),
                record.getBoolean(SILENT_APPROVAL_RECORDED_KEY)
            ));
        }
        prune();
    }

    private void prune() {
        if (this.entries.size() <= MAX_ENTRIES) {
            return;
        }
        this.entries.sort(Comparator.comparingLong(CompletedTaskRecord::completedAtGameTime).reversed());
        while (this.entries.size() > MAX_ENTRIES) {
            this.entries.removeLast();
        }
    }

    private record CompletedTaskRecord(CompanionTask task, long completedAtGameTime, boolean success, boolean silentApprovalRecorded) {
        private CompletedTaskRecord withSilentApprovalRecorded() {
            return new CompletedTaskRecord(this.task, this.completedAtGameTime, this.success, true);
        }
    }
}
