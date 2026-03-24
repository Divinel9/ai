package dev.aicompanion.mod.task.stats;

import dev.aicompanion.mod.task.history.TaskHistory.TaskRecord;
import java.util.List;

public final class TaskStatistics {
    public long getAverageCompletionTime(String taskType, List<TaskRecord> history) {
        if (taskType == null || taskType.isBlank() || history == null || history.isEmpty()) {
            return 0L;
        }
        return Math.round(history.stream()
            .filter(TaskRecord::success)
            .filter(record -> taskType.equals(record.taskId()))
            .mapToLong(TaskRecord::durationTicks)
            .average()
            .orElse(0.0D));
    }

    public float getSuccessRate(String taskType, List<TaskRecord> history) {
        if (taskType == null || taskType.isBlank() || history == null || history.isEmpty()) {
            return 0.0f;
        }
        long total = history.stream().filter(record -> taskType.equals(record.taskId())).count();
        if (total <= 0L) {
            return 0.0f;
        }
        long success = history.stream().filter(record -> taskType.equals(record.taskId()) && record.success()).count();
        return success / (float) total;
    }
}
