package dev.aicompanion.mod.task.report;

import dev.aicompanion.mod.task.history.TaskHistory.TaskRecord;
import dev.aicompanion.mod.task.evaluation.TaskScore;
import java.util.Comparator;
import java.util.List;

public final class TaskReportGenerator {
    public TaskReport generateReport(List<TaskScore> history) {
        if (history == null || history.isEmpty()) {
            return new TaskReport(0, 0.0D, 0.0D, "", "");
        }
        int total = history.size();
        double successRate = history.stream().filter(TaskScore::success).count() / (double) total;
        double avgScore = history.stream().mapToInt(TaskScore::score).average().orElse(0.0D);
        String best = history.stream().max(Comparator.comparingInt(TaskScore::score)).map(TaskScore::taskId).orElse("");
        String worst = history.stream().min(Comparator.comparingInt(TaskScore::score)).map(TaskScore::taskId).orElse("");
        return new TaskReport(total, successRate, avgScore, best, worst);
    }

    public String toStatusCode(TaskReport report) {
        return "task:report:total=" + report.total()
            + ":success_rate=" + String.format(java.util.Locale.ROOT, "%.2f", report.successRate())
            + ":avg_score=" + String.format(java.util.Locale.ROOT, "%.1f", report.avgScore());
    }

    public Phase51TaskReport generate(List<TaskRecord> history) {
        if (history == null || history.isEmpty()) {
            return new Phase51TaskReport(0, 0, 0, 0.0D, "");
        }
        int total = history.size();
        int successes = (int) history.stream().filter(TaskRecord::success).count();
        int failures = total - successes;
        double avgDuration = history.stream().mapToLong(TaskRecord::durationTicks).average().orElse(0.0D);
        String topTask = history.stream()
            .collect(java.util.stream.Collectors.groupingBy(TaskRecord::taskId, java.util.stream.Collectors.counting()))
            .entrySet().stream()
            .max(java.util.Map.Entry.<String, Long>comparingByValue().thenComparing(java.util.Map.Entry::getKey))
            .map(java.util.Map.Entry::getKey)
            .orElse("");
        return new Phase51TaskReport(total, successes, failures, avgDuration, topTask);
    }

    public String toStatusCode(Phase51TaskReport report) {
        return "task:report:total=" + report.totalTasks()
            + ":successes=" + report.successes()
            + ":failures=" + report.failures()
            + ":avg_duration=" + String.format(java.util.Locale.ROOT, "%.1f", report.avgDuration())
            + ":top=" + report.topTask();
    }

    public String toDailyStatusCode(Phase51TaskReport report) {
        if (report == null || report.totalTasks() <= 0) {
            return "task:daily_report:completed=0:failed=0:efficiency=0";
        }
        int efficiency = (int) Math.round((report.successes() / (double) report.totalTasks()) * 100.0D);
        return "task:daily_report:completed=" + report.successes()
            + ":failed=" + report.failures()
            + ":efficiency=" + Math.max(0, efficiency);
    }

    public record TaskReport(int total, double successRate, double avgScore, String bestTask, String worstTask) {
    }

    public record Phase51TaskReport(int totalTasks, int successes, int failures, double avgDuration, String topTask) {
    }
}
