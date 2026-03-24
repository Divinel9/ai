package dev.aicompanion.mod.task.multitask;

public final class RetryBackoffController {
    public static final int BACKOFF_BASE_TICKS = 40;

    public int calculateBackoff(String taskId, int attemptNumber) {
        int attempts = Math.max(0, attemptNumber);
        return (int) (BACKOFF_BASE_TICKS * Math.pow(2, attempts));
    }

    public boolean shouldRetry(String taskId, int attemptNumber, int maxAttempts) {
        return attemptNumber < Math.max(0, maxAttempts);
    }
}
