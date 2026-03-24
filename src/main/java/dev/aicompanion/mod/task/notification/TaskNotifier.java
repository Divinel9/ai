package dev.aicompanion.mod.task.notification;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public final class TaskNotifier {
    public static final double PROGRESS_NOTIFY_INTERVAL = 0.25D;
    public static final int COMPLETION_NOTIFY_DELAY_TICKS = 5;
    public static final int MAX_QUEUED_NOTIFICATIONS = 10;
    private final Deque<String> pending = new ArrayDeque<>();
    private final Map<String, Long> lastNotificationTick = new HashMap<>();

    public boolean shouldNotify(boolean critical, boolean success) {
        return critical || !success;
    }

    public String emit(String taskId, String eventType) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        String safeEventType = eventType == null || eventType.isBlank() ? "unknown" : eventType;
        return "task:notify:name=" + safeTaskId + ":event=" + safeEventType;
    }

    public String notify(String taskType, String event, int priority) {
        String code = formatNotification(taskType, event) + ":priority=" + Math.max(0, priority);
        enqueue(code);
        return code;
    }

    public boolean shouldNotify(int priority, int threshold) {
        return priority >= threshold;
    }

    public int getNotificationCooldown(String taskType) {
        if (taskType == null || taskType.isBlank()) {
            return 40;
        }
        String normalized = taskType.toLowerCase();
        if (normalized.contains("combat")) {
            return 10;
        }
        if (normalized.contains("build")) {
            return 40;
        }
        return 20;
    }

    public String formatNotification(String type, String event) {
        return "task:notify:name=" + (type == null || type.isBlank() ? "task" : type)
            + ":event=" + (event == null || event.isBlank() ? "unknown" : event);
    }

    public boolean shouldEmitProgress(double previousProgress, double currentProgress, long currentTick, String taskType) {
        if (currentProgress < previousProgress + PROGRESS_NOTIFY_INTERVAL) {
            return false;
        }
        long lastTick = this.lastNotificationTick.getOrDefault(taskType == null ? "task" : taskType, Long.MIN_VALUE);
        return lastTick == Long.MIN_VALUE || currentTick - lastTick >= getNotificationCooldown(taskType);
    }

    public void recordNotification(String taskType, long currentTick) {
        this.lastNotificationTick.put(taskType == null ? "task" : taskType, Math.max(0L, currentTick));
    }

    public java.util.Optional<String> poll() {
        return java.util.Optional.ofNullable(this.pending.pollFirst());
    }

    private void enqueue(String code) {
        if (code == null || code.isBlank()) {
            return;
        }
        this.pending.addLast(code);
        while (this.pending.size() > MAX_QUEUED_NOTIFICATIONS) {
            this.pending.removeFirst();
        }
    }
}
