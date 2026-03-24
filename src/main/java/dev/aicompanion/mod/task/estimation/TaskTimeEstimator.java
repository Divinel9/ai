package dev.aicompanion.mod.task.estimation;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.history.TaskHistory.TaskRecord;
import java.util.List;
import java.util.Locale;

public final class TaskTimeEstimator {
    private static final long DEFAULT_ESTIMATE = 200L;

    public long estimate(String taskType, List<TaskRecord> history) {
        List<Long> durations = history == null ? List.of() : history.stream()
            .filter(record -> record.taskId().equals(taskType) && record.success())
            .map(TaskRecord::durationTicks)
            .toList();
        if (durations.isEmpty()) {
            return DEFAULT_ESTIMATE;
        }
        return durations.get(durations.size() - 1);
    }

    public long getAverage(List<Long> durations) {
        if (durations == null || durations.isEmpty()) {
            return DEFAULT_ESTIMATE;
        }
        return Math.round(durations.stream().mapToLong(Long::longValue).average().orElse(DEFAULT_ESTIMATE));
    }

    public long estimateRemaining(CompanionTask task) {
        if (task == null) {
            return DEFAULT_ESTIMATE;
        }
        if (task.params().has("progress_pct")) {
            double progress = Math.max(0.0D, Math.min(1.0D, task.params().get("progress_pct").getAsDouble()));
            if (progress > 0.0D) {
                long elapsed = task.executionTicks();
                long projectedTotal = Math.round(elapsed / progress);
                return Math.max(0L, projectedTotal - elapsed);
            }
        }
        return Math.max(0L, task.maxDurationTicks() > 0L ? task.maxDurationTicks() - task.executionTicks() : DEFAULT_ESTIMATE);
    }

    public String emitEstimate(String taskType, long estimatedTicks) {
        String safeType = taskType == null || taskType.isBlank() ? "task" : taskType.toLowerCase(Locale.ROOT);
        return "task:estimate:" + safeType + ":" + Math.max(0L, estimatedTicks);
    }

    public String emitRemaining(String taskType, long estimatedTicks) {
        String safeType = taskType == null || taskType.isBlank() ? "task" : taskType.toLowerCase(Locale.ROOT);
        return "task:eta:name=" + safeType + ":ticks=" + Math.max(0L, estimatedTicks);
    }
}
