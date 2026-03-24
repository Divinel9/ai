package dev.aicompanion.mod.task;

import java.util.HashMap;
import java.util.Map;

public final class TaskRetryPolicy {
    static final int BASE_DELAY = 100;
    static final int MAX_RETRIES = 3;
    static final int MAX_DELAY = 800;
    private final Map<String, Integer> retryCounts = new HashMap<>();

    public int getRetryDelay(String taskId) {
        int retries = this.retryCounts.getOrDefault(taskId, 0);
        if (retries <= 0) {
            return BASE_DELAY;
        }
        return Math.min(MAX_DELAY, BASE_DELAY * (1 << retries));
    }

    public boolean canRetry(String taskId) {
        return this.retryCounts.getOrDefault(taskId, 0) < MAX_RETRIES;
    }

    public void recordRetry(String taskId) {
        this.retryCounts.merge(taskId, 1, Integer::sum);
    }

    public void resetRetries(String taskId) {
        this.retryCounts.remove(taskId);
    }
}
