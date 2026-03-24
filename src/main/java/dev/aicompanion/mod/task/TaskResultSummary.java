package dev.aicompanion.mod.task;

import java.util.List;

public final class TaskResultSummary {
    public record TaskResult(String taskId, String status, int ticksUsed, String detail) {}

    public String summarize(CompanionTask task) {
        if (task == null) {
            return "task:summary:status=unknown";
        }
        String detail = task.resultSummary().isBlank() ? task.reason() : task.resultSummary();
        return "task:summary:status="
            + task.status().name().toLowerCase(java.util.Locale.ROOT)
            + ":action=" + task.actionId()
            + ":ticks=" + task.executionTicks()
            + ":detail=" + sanitize(detail);
    }

    public String summarize(List<TaskResult> results) {
        int completed = countByStatus(results, "completed");
        int failed = countByStatus(results, "failed");
        int ticks = results == null ? 0 : results.stream().mapToInt(TaskResult::ticksUsed).sum();
        return "task:summary:completed=" + completed + ":failed=" + failed + ":ticks=" + ticks;
    }

    public int countByStatus(List<TaskResult> results, String status) {
        if (results == null || status == null) {
            return 0;
        }
        return (int) results.stream().filter(result -> status.equals(result.status())).count();
    }

    private static String sanitize(String detail) {
        if (detail == null || detail.isBlank()) {
            return "none";
        }
        return detail.replace(' ', '_');
    }
}
