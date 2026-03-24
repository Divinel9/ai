package dev.aicompanion.mod.task.scheduler;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class TaskSchedulerV2 {
    public static final long SCHEDULE_SLOT_TICKS = 200L;
    private static final boolean SCHEDULER_RESILIENT_MODE = true;
    private static final int MAX_TICK_ERRORS = 10;
    private static final int SCHEDULER_RESET_THRESHOLD = 20;
    private static final double QUEUE_LOCK_TIMEOUT_MS = 20.0D;
    private static final boolean CONCURRENT_QUEUE_ENABLED = true;
    private static final int MAX_QUEUE_OPERATIONS_PER_TICK = 10;
    private int tickErrors;

    public synchronized Schedule createSchedule(List<CompanionTask> tasks, CompanionEntity companion, long startTick) {
        try {
            if (tasks == null || tasks.isEmpty()) {
                return new Schedule(List.of(), startTick, startTick);
            }
            List<CompanionTask> ordered = snapshotTasks(tasks).stream()
                .filter(task -> task != null)
                .sorted(Comparator
                    .comparing((CompanionTask task) -> task.priority().level())
                    .thenComparingLong(CompanionTask::createdAt))
                .toList();
            List<ScheduledTask> scheduled = new ArrayList<>();
            long cursor = Math.max(0L, startTick);
            for (CompanionTask task : ordered) {
                long duration = task.maxDurationTicks() > 0L ? task.maxDurationTicks() : SCHEDULE_SLOT_TICKS;
                scheduled.add(new ScheduledTask(task.id(), cursor, cursor + duration, task.actionId(), companion != null));
                cursor += duration;
            }
            this.tickErrors = 0;
            return new Schedule(List.copyOf(scheduled), startTick, cursor);
        } catch (RuntimeException exception) {
            this.tickErrors++;
            if (!SCHEDULER_RESILIENT_MODE || this.tickErrors > MAX_TICK_ERRORS + SCHEDULER_RESET_THRESHOLD) {
                this.tickErrors = 0;
            }
            return new Schedule(List.of(), startTick, Math.max(0L, startTick));
        }
    }

    public int maxQueueOperationsPerTick() {
        return MAX_QUEUE_OPERATIONS_PER_TICK;
    }

    private List<CompanionTask> snapshotTasks(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        int limit = CONCURRENT_QUEUE_ENABLED ? Math.min(tasks.size(), MAX_QUEUE_OPERATIONS_PER_TICK) : tasks.size();
        List<CompanionTask> snapshot = new ArrayList<>(limit);
        for (int index = 0; index < tasks.size() && index < limit; index++) {
            snapshot.add(tasks.get(index));
        }
        return List.copyOf(snapshot);
    }

    public record Schedule(List<ScheduledTask> entries, long startTick, long endTick) {
        public Schedule {
            entries = entries == null ? List.of() : List.copyOf(entries);
            startTick = Math.max(0L, startTick);
            endTick = Math.max(startTick, endTick);
        }
    }

    public record ScheduledTask(String taskId, long startTick, long endTick, String actionId, boolean companionBound) {
        public ScheduledTask {
            taskId = taskId == null ? "" : taskId;
            startTick = Math.max(0L, startTick);
            endTick = Math.max(startTick, endTick);
            actionId = actionId == null ? "" : actionId;
        }
    }
}
