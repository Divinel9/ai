package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.TaskResultSummary;
import java.util.Map;

public final class ParallelResultAggregator {
    public static final int AGGREGATE_TIMEOUT_TICKS = 200;

    public AggregatedResult aggregate(Map<String, TaskResultSummary.TaskResult> results) {
        if (results == null || results.isEmpty()) {
            return new AggregatedResult(0, 0, "task:parallel:results=0");
        }
        int successCount = 0;
        for (TaskResultSummary.TaskResult result : results.values()) {
            if (result != null && "completed".equals(result.status())) {
                successCount++;
            }
        }
        return new AggregatedResult(results.size(), successCount, "task:parallel:results=" + results.size() + ":success=" + successCount);
    }

    public record AggregatedResult(int totalResults, int successfulResults, String statusCode) {}
}
