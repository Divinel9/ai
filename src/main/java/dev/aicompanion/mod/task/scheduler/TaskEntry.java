package dev.aicompanion.mod.task.scheduler;

import java.util.Map;

public record TaskEntry(String id, int priority, long estimatedTicks, Map<String, String> params) implements Comparable<TaskEntry> {
    public TaskEntry(String id, int priority, long estimatedTicks) {
        this(id, priority, estimatedTicks, Map.of());
    }

    public TaskEntry {
        id = id == null ? "" : id;
        estimatedTicks = Math.max(0L, estimatedTicks);
        params = Map.copyOf(params == null ? Map.of() : params);
    }

    @Override
    public int compareTo(TaskEntry other) {
        if (other == null) {
            return -1;
        }
        int priorityCompare = Integer.compare(other.priority, this.priority);
        if (priorityCompare != 0) {
            return priorityCompare;
        }
        return Long.compare(this.estimatedTicks, other.estimatedTicks);
    }

    public boolean isExpired(long currentTick, long maxAge) {
        return maxAge > 0L && getAge(currentTick) > maxAge;
    }

    public long getAge(long currentTick) {
        long createdTick = parseLong(this.params.get("createdTick"), currentTick);
        return Math.max(0L, currentTick - createdTick);
    }

    public String emitCode() {
        return "task:entry:id=" + this.id + ":priority=" + this.priority + ":eta=" + this.estimatedTicks;
    }

    private static long parseLong(String value, long fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
