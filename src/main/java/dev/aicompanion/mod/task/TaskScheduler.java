package dev.aicompanion.mod.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public final class TaskScheduler {
    static final int MAX_SCHEDULED = 10;
    private final PriorityQueue<ScheduledTask> queue = new PriorityQueue<>(Comparator.comparingLong(ScheduledTask::executionTick));
    private final Map<String, ScheduledEntry> entries = new LinkedHashMap<>();

    public record ScheduledTask(String taskId, long executionTick) {}
    public record ScheduledEntry(String taskId, String actionId, TaskPriority priority, long executionTick) {}

    public boolean schedule(String taskId, long executionTick) {
        if (taskId == null || taskId.isBlank() || this.queue.size() >= MAX_SCHEDULED) {
            return false;
        }
        this.queue.add(new ScheduledTask(taskId, executionTick));
        this.entries.put(taskId, new ScheduledEntry(taskId, "", TaskPriority.NORMAL, executionTick));
        return true;
    }

    public boolean schedule(CompanionTask task, long executionTick) {
        if (task == null || task.id().isBlank() || this.queue.size() >= MAX_SCHEDULED) {
            return false;
        }
        this.queue.add(new ScheduledTask(task.id(), executionTick));
        this.entries.put(task.id(), new ScheduledEntry(task.id(), task.actionId(), task.priority(), executionTick));
        return true;
    }

    public List<String> getReadyTasks(long currentTick) {
        return getReadyEntries(currentTick).stream().map(ScheduledEntry::taskId).toList();
    }

    public List<ScheduledEntry> getReadyEntries(long currentTick) {
        List<String> ready = new ArrayList<>();
        List<ScheduledEntry> detailed = new ArrayList<>();
        while (!this.queue.isEmpty() && this.queue.peek().executionTick() <= currentTick) {
            ScheduledTask task = this.queue.poll();
            ready.add(task.taskId());
            detailed.add(this.entries.getOrDefault(task.taskId(), new ScheduledEntry(task.taskId(), "", TaskPriority.NORMAL, task.executionTick())));
            this.entries.remove(task.taskId());
        }
        return List.copyOf(detailed);
    }

    public void cancel(String taskId) {
        this.queue.removeIf(task -> task.taskId().equals(taskId));
        this.entries.remove(taskId);
    }

    public String statusCode() {
        return "task:scheduler:queued=" + this.queue.size() + ":entries=" + this.entries.size();
    }
}
