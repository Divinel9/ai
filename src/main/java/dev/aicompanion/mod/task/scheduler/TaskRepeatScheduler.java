package dev.aicompanion.mod.task.scheduler;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class TaskRepeatScheduler {
    private static final int MIN_REPEAT_INTERVAL_TICKS = 10;
    private static final int MAX_REPEAT_TASKS = 10;
    private static final int MISSED_EXECUTION_GRACE = 100;
    private final Map<String, RepeatEntry> repeats = new LinkedHashMap<>();

    public void scheduleRepeat(CompanionTask task, int intervalTicks) {
        if (task == null || intervalTicks <= 0 || this.repeats.size() >= MAX_REPEAT_TASKS) {
            return;
        }
        int safeInterval = Math.max(MIN_REPEAT_INTERVAL_TICKS, intervalTicks);
        this.repeats.put(task.id(), new RepeatEntry(task, safeInterval, task.createdAt() + safeInterval));
    }

    public Optional<CompanionTask> poll(long currentTick) {
        for (RepeatEntry entry : this.repeats.values()) {
            if (currentTick >= entry.nextTick()) {
                entry.advance();
                return Optional.of(CompanionTask.fromNbt(entry.task().toNbt()));
            }
        }
        return Optional.empty();
    }

    private static final class RepeatEntry {
        private final CompanionTask task;
        private final int intervalTicks;
        private long nextTick;

        private RepeatEntry(CompanionTask task, int intervalTicks, long nextTick) {
            this.task = CompanionTask.fromNbt(task.toNbt());
            this.intervalTicks = intervalTicks;
            this.nextTick = nextTick;
        }

        private CompanionTask task() {
            return this.task;
        }

        private long nextTick() {
            return this.nextTick;
        }

        private void advance() {
            long drift = this.nextTick + this.intervalTicks;
            this.nextTick = Math.max(drift, this.nextTick + MISSED_EXECUTION_GRACE);
        }
    }
}
