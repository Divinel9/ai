package dev.aicompanion.mod.task.timeline;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class TaskTimeline {
    private final Deque<TimelineEntry> entries = new ArrayDeque<>();

    public void record(String taskId, String event, long tick) {
        if (taskId == null || taskId.isBlank() || event == null || event.isBlank()) {
            return;
        }
        this.entries.addLast(new TimelineEntry(taskId, event, Math.max(0L, tick)));
    }

    public List<TimelineEntry> getTimeline(int lastTicks) {
        if (lastTicks <= 0) {
            return List.of();
        }
        long latest = this.entries.isEmpty() ? 0L : this.entries.getLast().tick();
        long cutoff = Math.max(0L, latest - lastTicks);
        return this.entries.stream().filter(entry -> entry.tick() >= cutoff).toList();
    }

    public record TimelineEntry(String taskId, String event, long tick) {
    }
}
