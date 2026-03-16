package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class CompanionTaskQueue {
    private static final String TASKS_KEY = "Tasks";
    private static final String PAUSED_KEY = "Paused";
    private final Deque<CompanionTask> tasks = new ArrayDeque<>();
    private boolean paused;

    public void replaceWith(List<CompanionTask> newTasks, long gameTime, String reason) {
        cancelAll(gameTime, reason);
        this.tasks.clear();
        if (newTasks != null) {
            this.tasks.addAll(newTasks);
        }
    }

    public void enqueue(CompanionTask task) {
        if (task != null) {
            this.tasks.addLast(task);
        }
    }

    public void cancelAll(long gameTime, String reason) {
        for (CompanionTask task : this.tasks) {
            if (!task.isTerminal()) {
                task.markCancelled(gameTime, reason);
            }
        }
    }

    public void replaceFollowers(List<CompanionTask> newFollowers, long gameTime, String reason) {
        pruneFinishedHeads();
        if (this.tasks.isEmpty()) {
            this.tasks.clear();
            if (newFollowers != null) {
                this.tasks.addAll(newFollowers);
            }
            return;
        }

        CompanionTask head = this.tasks.peekFirst();
        Deque<CompanionTask> rebuilt = new ArrayDeque<>();
        rebuilt.addLast(head);
        boolean skippedHead = false;
        for (CompanionTask task : this.tasks) {
            if (!skippedHead) {
                skippedHead = true;
                continue;
            }
            if (!task.isTerminal()) {
                task.markCancelled(gameTime, reason);
            }
        }
        if (newFollowers != null) {
            rebuilt.addAll(newFollowers);
        }
        this.tasks.clear();
        this.tasks.addAll(rebuilt);
    }

    public Optional<CompanionTask> peek() {
        pruneFinishedHeads();
        return Optional.ofNullable(this.tasks.peekFirst());
    }

    public void markHeadActive(long gameTime) {
        peek().ifPresent(task -> {
            if (task.status() == TaskStatus.PENDING) {
                task.markActive(gameTime);
            }
        });
    }

    public void completeHead(long gameTime, String reason) {
        peek().ifPresent(task -> task.markCompleted(gameTime, reason));
        pruneFinishedHeads();
    }

    public void failHead(long gameTime, String reason) {
        peek().ifPresent(task -> task.markFailed(gameTime, reason));
        pruneFinishedHeads();
    }

    public boolean isPaused() {
        return this.paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean hasRunnableTask() {
        return !this.paused && peek().isPresent();
    }

    public int size() {
        pruneFinishedHeads();
        return this.tasks.size();
    }

    public List<CompanionTask> snapshot() {
        pruneFinishedHeads();
        return List.copyOf(this.tasks);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (CompanionTask task : this.tasks) {
            list.add(task.toNbt());
        }
        nbt.put(TASKS_KEY, list);
        nbt.putBoolean(PAUSED_KEY, this.paused);
    }

    public void readNbt(NbtCompound nbt) {
        this.tasks.clear();
        this.paused = nbt.getBoolean(PAUSED_KEY);
        NbtList list = nbt.getList(TASKS_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            this.tasks.addLast(CompanionTask.fromNbt((NbtCompound) element));
        }
        pruneFinishedHeads();
    }

    private void pruneFinishedHeads() {
        while (!this.tasks.isEmpty() && this.tasks.peekFirst().isTerminal()) {
            this.tasks.removeFirst();
        }
    }
}
