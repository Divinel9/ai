package dev.aicompanion.mod.task.preemption;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;

public final class TaskPreemptionManager {
    public static final double EMERGENCY_PRIORITY_THRESHOLD = 0.9D;
    private static final int STATE_SAVE_MAX_SIZE = 5;
    private static final long PREEMPTION_COOLDOWN_TICKS = 40L;
    public static final int MAX_PREEMPT_DEPTH = 3;
    public static final int MAX_PREEMPTION_DEPTH = MAX_PREEMPT_DEPTH;
    private final Deque<SavedTaskState> preemptedTasks = new ArrayDeque<>();
    private long lastPreemptionTick = Long.MIN_VALUE;

    public boolean preempt(String currentTaskId, String urgentTaskId) {
        if (currentTaskId == null || currentTaskId.isBlank() || urgentTaskId == null || urgentTaskId.isBlank()) {
            return false;
        }
        if (this.preemptedTasks.size() >= MAX_PREEMPT_DEPTH) {
            return false;
        }
        this.preemptedTasks.push(new SavedTaskState(currentTaskId, urgentTaskId, 0L, TaskPriority.NORMAL));
        return true;
    }

    public boolean preempt(CompanionTask currentTask, CompanionTask urgentTask) {
        if (currentTask == null || urgentTask == null || !urgentTask.priority().isHigherThan(currentTask.priority())) {
            return false;
        }
        return saveAndPreempt(currentTask, urgentTask, currentTask.updatedAt());
    }

    public Optional<String> resume() {
        return Optional.ofNullable(this.preemptedTasks.poll()).map(SavedTaskState::taskId);
    }

    public int getPreemptDepth() {
        return this.preemptedTasks.size();
    }

    public boolean saveAndPreempt(CompanionTask currentTask, CompanionTask urgentTask, long tick) {
        if (currentTask == null || urgentTask == null || this.preemptedTasks.size() >= STATE_SAVE_MAX_SIZE) {
            return false;
        }
        if (this.lastPreemptionTick != Long.MIN_VALUE && tick - this.lastPreemptionTick < PREEMPTION_COOLDOWN_TICKS) {
            return false;
        }
        this.preemptedTasks.push(new SavedTaskState(currentTask.id(), urgentTask.id(), Math.max(0L, tick), currentTask.priority()));
        this.lastPreemptionTick = Math.max(0L, tick);
        return true;
    }

    public record SavedTaskState(String taskId, String urgentTaskId, long tick, TaskPriority previousPriority) {
        public SavedTaskState {
            taskId = taskId == null ? "" : taskId;
            urgentTaskId = urgentTaskId == null ? "" : urgentTaskId;
            tick = Math.max(0L, tick);
            previousPriority = previousPriority == null ? TaskPriority.NORMAL : previousPriority;
        }
    }
}
