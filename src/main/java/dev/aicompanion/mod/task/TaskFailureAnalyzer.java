package dev.aicompanion.mod.task;

import dev.aicompanion.mod.task.history.TaskHistory;
import java.util.Locale;

public final class TaskFailureAnalyzer {
    public FailureReport analyze(CompanionTask task, TaskHistory history) {
        String reason = task == null ? "" : normalize(task.reason());
        String category = categorize(reason);
        double recentFailureRate = history == null ? 0.0D : 1.0D - history.getSuccessRate();
        double retryConfidence = Math.max(0.0D, Math.min(1.0D, 1.0D - recentFailureRate));
        return new FailureReport(category, reason.isBlank() ? "unknown" : reason, retryConfidence);
    }

    public String categorize(String reason) {
        String normalized = normalize(reason);
        if (normalized.contains("timeout") || normalized.contains("delay")) {
            return "timeout";
        }
        if (normalized.contains("danger") || normalized.contains("hostile") || normalized.contains("damage")) {
            return "danger";
        }
        if (normalized.contains("resource") || normalized.contains("inventory") || normalized.contains("tool")) {
            return "resource";
        }
        if (normalized.contains("path") || normalized.contains("route") || normalized.contains("stuck")) {
            return "navigation";
        }
        return normalized.isBlank() ? "unknown" : "logic";
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record FailureReport(String category, String reason, double retryConfidence) {
        public FailureReport {
            category = category == null || category.isBlank() ? "unknown" : category;
            reason = reason == null || reason.isBlank() ? "unknown" : reason;
            retryConfidence = Math.max(0.0D, Math.min(1.0D, retryConfidence));
        }

        public String statusCode() {
            return "task:failure:category=" + this.category + ":retry_confidence=" + String.format(Locale.ROOT, "%.2f", this.retryConfidence);
        }

        public String summary() {
            return statusCode() + ":reason=" + this.reason;
        }
    }
}
