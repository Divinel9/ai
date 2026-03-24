package dev.aicompanion.mod.task;

import dev.aicompanion.mod.task.history.TaskHistory;
import java.util.Comparator;

public final class TaskHistoryAnalyzer {
    public HistoryReport analyze(TaskHistory history) {
        if (history == null || history.getHistory().isEmpty()) {
            return new HistoryReport(0.0D, 0, 0L, "none", "task:history:empty=true");
        }
        double successRate = history.getSuccessRate();
        int total = history.getHistory().size();
        long averageDuration = Math.round(history.getHistory().stream().mapToLong(TaskHistory.TaskRecord::durationTicks).average().orElse(0.0D));
        String commonFailure = history.getHistory().stream()
            .filter(record -> !record.success())
            .map(TaskHistory.TaskRecord::failureReason)
            .filter(reason -> reason != null && !reason.isBlank())
            .max(Comparator.comparingInt(String::length))
            .orElse("none");
        return new HistoryReport(successRate, total, averageDuration, commonFailure,
            "task:history:success=" + Math.round(successRate * 100.0D) + ":total=" + total + ":avg_ticks=" + averageDuration);
    }

    public record HistoryReport(double successRate, int total, long averageDurationTicks, String commonFailure, String statusCode) {
        public HistoryReport {
            successRate = Math.max(0.0D, Math.min(1.0D, successRate));
            total = Math.max(0, total);
            averageDurationTicks = Math.max(0L, averageDurationTicks);
            commonFailure = commonFailure == null || commonFailure.isBlank() ? "none" : commonFailure;
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
