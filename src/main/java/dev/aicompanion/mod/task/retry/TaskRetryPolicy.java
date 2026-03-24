package dev.aicompanion.mod.task.retry;

public final class TaskRetryPolicy {
    public static final int MAX_RETRIES = 3;
    public static final long BASE_BACKOFF = 100L;
    public static final long BASE_BACKOFF_TICKS = BASE_BACKOFF;
    public static final double BACKOFF_MULTIPLIER = 2.0D;

    public boolean shouldRetry(int failCount) {
        return failCount > 0 && failCount <= MAX_RETRIES;
    }

    public boolean shouldRetry(dev.aicompanion.mod.task.CompanionTask task) {
        return task != null && task.canRetry();
    }

    public long getBackoffTicks(int failCount) {
        if (failCount <= 0) {
            return BASE_BACKOFF;
        }
        return Math.round(BASE_BACKOFF * Math.pow(BACKOFF_MULTIPLIER, Math.max(0, failCount - 1)));
    }

    public String emitRetryCode(String taskId, int attempt) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:retry:name=" + safeTaskId + ":attempt=" + Math.max(1, attempt);
    }

    public boolean retryableReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return true;
        }
        String normalized = reason.toLowerCase(java.util.Locale.ROOT);
        return !(normalized.contains("invalid") || normalized.contains("unsupported") || normalized.contains("missing_"));
    }
}
