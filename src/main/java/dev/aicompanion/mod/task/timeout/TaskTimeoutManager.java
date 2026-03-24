package dev.aicompanion.mod.task.timeout;

import java.util.HashMap;
import java.util.Map;

public final class TaskTimeoutManager {
    public static final long DEFAULT_TIMEOUT = 6000L;
    public static final long DEFAULT_TIMEOUT_TICKS = DEFAULT_TIMEOUT;
    private static final long SESSION_TIMEOUT_TICKS = 72000L;
    private static final long CLEANUP_CHECK_INTERVAL = 6000L;
    private static final int MAX_IDLE_SESSIONS = 10;
    private static final double WARNING_RATIO = 0.8D;
    private static final long CLEANUP_GRACE_TICKS = 20L;
    private final Map<String, TimeoutWindow> timeouts = new HashMap<>();
    private final Map<String, Long> sessionLastActive = new HashMap<>();

    public void startTimer(String taskId, long startTick, long timeout) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.timeouts.put(taskId, new TimeoutWindow(Math.max(0L, startTick), timeout <= 0L ? DEFAULT_TIMEOUT : timeout));
    }

    public boolean isTimedOut(String taskId, long currentTick) {
        TimeoutWindow window = this.timeouts.get(taskId);
        return window != null && currentTick - window.startTick() > window.timeout();
    }

    public boolean isTimedOut(dev.aicompanion.mod.task.CompanionTask task, long currentTick) {
        if (task == null) {
            return false;
        }
        long timeout = task.maxDurationTicks() > 0L ? task.maxDurationTicks() : DEFAULT_TIMEOUT_TICKS;
        return currentTick - task.createdAt() > timeout;
    }

    public String emitTimeoutCode(String taskId) {
        return "task:timeout:" + (taskId == null || taskId.isBlank() ? "task" : taskId);
    }

    public String emitTimeoutCode(String taskId, long elapsedTicks) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:timeout:name=" + safeTaskId + ":elapsed=" + Math.max(0L, elapsedTicks);
    }

    public boolean isWarning(String taskId, long currentTick) {
        TimeoutWindow window = this.timeouts.get(taskId);
        if (window == null || window.timeout() <= 0L) {
            return false;
        }
        long elapsed = Math.max(0L, currentTick - window.startTick());
        return elapsed >= Math.round(window.timeout() * WARNING_RATIO) && elapsed < window.timeout();
    }

    public boolean shouldCleanup(String taskId, long currentTick) {
        TimeoutWindow window = this.timeouts.get(taskId);
        return window != null && currentTick - window.startTick() >= window.timeout() + CLEANUP_GRACE_TICKS;
    }

    public void touchSession(String sessionId, long currentTick) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        this.sessionLastActive.put(sessionId, Math.max(0L, currentTick));
        trimSessions();
    }

    public boolean isSessionExpired(String sessionId, long currentTick) {
        Long lastActive = sessionId == null ? null : this.sessionLastActive.get(sessionId);
        return lastActive != null && currentTick - lastActive >= SESSION_TIMEOUT_TICKS;
    }

    public boolean shouldCleanupSessions(long currentTick) {
        return currentTick >= 0L && currentTick % CLEANUP_CHECK_INTERVAL == 0L;
    }

    public int cleanupIdleSessions(long currentTick) {
        int before = this.sessionLastActive.size();
        this.sessionLastActive.entrySet().removeIf(entry -> isSessionExpired(entry.getKey(), currentTick));
        trimSessions();
        return Math.max(0, before - this.sessionLastActive.size());
    }

    private void trimSessions() {
        while (this.sessionLastActive.size() > MAX_IDLE_SESSIONS) {
            String oldest = this.sessionLastActive.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest == null) {
                break;
            }
            this.sessionLastActive.remove(oldest);
        }
    }

    private record TimeoutWindow(long startTick, long timeout) {
    }
}
