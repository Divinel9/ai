package dev.aicompanion.mod.task;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import dev.aicompanion.mod.task.history.TaskHistory;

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

    public RetryDecision decide(CompanionTask task, TaskHistory history) {
        if (task == null) {
            return new RetryDecision(false, 0, "missing_task");
        }
        if (!canRetry(task.id()) || !task.canRetry()) {
            return new RetryDecision(false, 0, "retry_limit");
        }
        String category = classifyReason(task.reason());
        if (Set.of("cancelled", "unsafe").contains(category)) {
            return new RetryDecision(false, 0, category);
        }
        int delay = getRetryDelay(task.id());
        double successRate = history == null ? 0.0D : history.getSuccessRate();
        if ("logic".equals(category) && successRate < 0.2D) {
            return new RetryDecision(false, 0, "persistent_logic_failure");
        }
        return new RetryDecision(true, delay, category);
    }

    public String classifyReason(String reason) {
        String normalized = Optional.ofNullable(reason).orElse("").trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("cancel")) {
            return "cancelled";
        }
        if (normalized.contains("danger") || normalized.contains("unsafe")) {
            return "unsafe";
        }
        if (normalized.contains("resource") || normalized.contains("tool")) {
            return "resource";
        }
        if (normalized.contains("timeout") || normalized.contains("delay")) {
            return "timeout";
        }
        return normalized.isBlank() ? "unknown" : "logic";
    }

    public record RetryDecision(boolean canRetry, int delayTicks, String reasonCategory) {
        public RetryDecision {
            delayTicks = Math.max(0, delayTicks);
            reasonCategory = reasonCategory == null || reasonCategory.isBlank() ? "unknown" : reasonCategory;
        }

        public String statusCode() {
            return "task:retry:allowed=" + this.canRetry + ":delay=" + this.delayTicks + ":category=" + this.reasonCategory;
        }
    }
}
