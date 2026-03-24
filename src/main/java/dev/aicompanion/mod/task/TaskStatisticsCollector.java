package dev.aicompanion.mod.task;

import dev.aicompanion.mod.task.history.TaskHistory;
import dev.aicompanion.mod.task.stats.TaskStatistics;
import java.util.List;

public final class TaskStatisticsCollector {
    private final TaskStatistics statistics = new TaskStatistics();

    public StatsSnapshot collect(String taskType, List<TaskHistory.TaskRecord> history) {
        long average = this.statistics.getAverageCompletionTime(taskType, history);
        double successRate = this.statistics.getSuccessRate(taskType, history);
        return new StatsSnapshot(average, successRate, history == null ? 0 : history.size());
    }

    public record StatsSnapshot(long averageTicks, double successRate, int samples) {
        public String statusCode() {
            return "task:statistics:avg=" + this.averageTicks + ":success=" + String.format(java.util.Locale.ROOT, "%.2f", this.successRate) + ":samples=" + this.samples;
        }
    }
}
