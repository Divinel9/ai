package dev.aicompanion.mod.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public final class TaskScheduler {
    static final int MAX_SCHEDULED = 10;
    private final PriorityQueue<ScheduledTask> queue = new PriorityQueue<>(Comparator.comparingLong(ScheduledTask::executionTick));

    public record ScheduledTask(String taskId, long executionTick) {}

    public boolean schedule(String taskId, long executionTick) {
        if (taskId == null || taskId.isBlank() || this.queue.size() >= MAX_SCHEDULED) {
            return false;
        }
        this.queue.add(new ScheduledTask(taskId, executionTick));
        return true;
    }

    public List<String> getReadyTasks(long currentTick) {
        List<String> ready = new ArrayList<>();
        while (!this.queue.isEmpty() && this.queue.peek().executionTick() <= currentTick) {
            ready.add(this.queue.poll().taskId());
        }
        return List.copyOf(ready);
    }

    public void cancel(String taskId) {
        this.queue.removeIf(task -> task.taskId().equals(taskId));
    }
}
