package dev.aicompanion.mod.task.aggregate;

import dev.aicompanion.mod.task.evaluation.TaskScore;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class TaskResultAggregator {
    private static final double PARTIAL_SUCCESS_THRESHOLD = 0.5D;

    public AggregateResult aggregate(Collection<TaskScore> scores) {
        if (scores == null || scores.isEmpty()) {
            return new AggregateResult(0, 0.0D, 0);
        }
        List<TaskScore> snapshot = new ArrayList<>(scores);
        double average = snapshot.stream().mapToInt(TaskScore::score).average().orElse(0.0D);
        int successes = (int) snapshot.stream().filter(TaskScore::success).count();
        return new AggregateResult(snapshot.size(), average, successes);
    }

    public String aggregate(List<Map<String, Object>> results) {
        return aggregateMaps(results);
    }

    public String aggregateMaps(List<Map<String, Object>> results) {
        double successRate = getSuccessRate(results);
        String outcome = successRate >= 1.0D ? "complete" : successRate >= PARTIAL_SUCCESS_THRESHOLD ? "partial" : "failed";
        return "task:aggregate:outcome=" + outcome
            + ":success_rate=" + String.format(java.util.Locale.ROOT, "%.2f", successRate)
            + ":avg_duration=" + getAverageDuration(results)
            + ":resources=" + getTotalResourcesUsed(results);
    }

    public double getSuccessRate(List<Map<String, Object>> results) {
        if (results == null || results.isEmpty()) {
            return 0.0D;
        }
        long successes = results.stream()
            .filter(result -> Boolean.TRUE.equals(result == null ? null : result.get("success")))
            .count();
        return successes / (double) results.size();
    }

    public long getAverageDuration(List<Map<String, Object>> results) {
        if (results == null || results.isEmpty()) {
            return 0L;
        }
        return Math.round(results.stream()
            .mapToLong(result -> {
                Object value = result == null ? null : result.get("duration");
                return value instanceof Number number ? number.longValue() : 0L;
            })
            .average()
            .orElse(0.0D));
    }

    public int getTotalResourcesUsed(List<Map<String, Object>> results) {
        if (results == null || results.isEmpty()) {
            return 0;
        }
        return results.stream()
            .mapToInt(result -> {
                Object value = result == null ? null : result.get("resources");
                return value instanceof Number number ? number.intValue() : 0;
            })
            .sum();
    }

    public record AggregateResult(int total, double averageScore, int successes) {
    }
}
