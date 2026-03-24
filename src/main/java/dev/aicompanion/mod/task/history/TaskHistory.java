package dev.aicompanion.mod.task.history;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class TaskHistory {
    public static final int MAX_HISTORY = 50;
    public static final int MAX_HISTORY_SIZE = 20;
    private final Deque<TaskRecord> history = new ArrayDeque<>();

    public record TaskRecord(String taskId, String status, long durationTicks, long completeTick, String failureReason) {
        public TaskRecord {
            taskId = taskId == null ? "" : taskId;
            status = status == null || status.isBlank() ? "unknown" : status;
            durationTicks = Math.max(0L, durationTicks);
            completeTick = Math.max(0L, completeTick);
            failureReason = failureReason == null ? "" : failureReason;
        }

        public TaskRecord(String taskId, boolean success, long durationTicks, long completeTick) {
            this(taskId, success ? "completed" : "failed", durationTicks, completeTick, success ? "" : "unknown");
        }

        public boolean success() {
            return "completed".equalsIgnoreCase(this.status);
        }
    }

    public void record(TaskRecord entry) {
        if (entry == null) {
            return;
        }
        this.history.addLast(entry);
        while (this.history.size() > MAX_HISTORY_SIZE) {
            this.history.removeFirst();
        }
    }

    public List<TaskRecord> getHistory() {
        return List.copyOf(this.history);
    }

    public double getSuccessRate() {
        if (this.history.isEmpty()) {
            return 0.0D;
        }
        long successCount = this.history.stream().filter(TaskRecord::success).count();
        return successCount / (double) this.history.size();
    }
}
