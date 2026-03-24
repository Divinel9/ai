package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.List;

public final class TaskExecutionLog {
    static final int MAX_LOG_ENTRIES = 200;
    private final ArrayDeque<LogEntry> entries = new ArrayDeque<>();

    public record LogEntry(String taskId, String event, String detail, long tick) {}

    public void log(String taskId, String event, long tick) {
        log(taskId, event, "", tick);
    }

    public void log(String taskId, String event, String detail, long tick) {
        this.entries.addLast(new LogEntry(
            taskId == null ? "" : taskId,
            event == null ? "" : event,
            detail == null ? "" : detail,
            Math.max(0L, tick)
        ));
        while (this.entries.size() > MAX_LOG_ENTRIES) {
            this.entries.removeFirst();
        }
    }

    public List<LogEntry> getLog(String taskId) {
        return this.entries.stream().filter(entry -> entry.taskId().equals(taskId)).toList();
    }

    public List<LogEntry> getAllLogs() {
        return List.copyOf(this.entries);
    }

    public String toStatusCode(String taskId, String event) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        String safeEvent = event == null || event.isBlank() ? "unknown" : event;
        return "task:log:name=" + safeTaskId + ":event=" + safeEvent;
    }
}
