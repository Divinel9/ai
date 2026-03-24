package dev.aicompanion.mod.task.analysis;

import dev.aicompanion.mod.task.TaskExecutionLog;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

public final class TaskExecutionAnalyzer {
    private static final int ANALYSIS_HISTORY_SIZE = 50;
    private static final int MIN_SAMPLES_FOR_STATS = 5;
    private static final double EFFICIENCY_GOOD_THRESHOLD = 0.8D;

    public String analyzeBottleneck(List<TaskExecutionLog.LogEntry> logs) {
        ExecutionStats stats = analyze(logs);
        if (stats.sampleCount() == 0) {
            return "task:analysis:bottleneck=none";
        }
        if (stats.blockedCount() >= stats.retryCount() && stats.blockedCount() > 0L) {
            return "task:analysis:bottleneck=blocked";
        }
        if (stats.retryCount() > 0L) {
            return "task:analysis:bottleneck=retry";
        }
        if (stats.averageEfficiency() < EFFICIENCY_GOOD_THRESHOLD && stats.sampleCount() >= MIN_SAMPLES_FOR_STATS) {
            return "task:analysis:bottleneck=efficiency";
        }
        return "task:analysis:bottleneck=throughput";
    }

    public String summarizeExecution(List<TaskExecutionLog.LogEntry> logs) {
        ExecutionStats stats = analyze(logs);
        if (stats.sampleCount() == 0) {
            return "task:analysis:summary=empty";
        }
        return "task:analysis:completed=" + stats.completedCount()
            + ":failed=" + stats.failedCount()
            + ":blocked=" + stats.blockedCount()
            + ":avg_ticks=" + stats.averageDurationTicks()
            + ":success_rate=" + format(stats.successRate())
            + ":efficiency=" + format(stats.averageEfficiency());
    }

    public ExecutionStats analyze(List<TaskExecutionLog.LogEntry> logs) {
        if (logs == null || logs.isEmpty()) {
            return ExecutionStats.empty();
        }
        List<TaskExecutionLog.LogEntry> trimmed = logs.subList(Math.max(0, logs.size() - ANALYSIS_HISTORY_SIZE), logs.size());
        long completed = 0L;
        long failed = 0L;
        long blocked = 0L;
        long retry = 0L;
        long totalDuration = 0L;
        long durationSamples = 0L;
        double totalEfficiency = 0.0D;
        int efficiencySamples = 0;
        ArrayDeque<TaskExecutionLog.LogEntry> recent = new ArrayDeque<>(trimmed);
        while (!recent.isEmpty()) {
            TaskExecutionLog.LogEntry entry = recent.removeFirst();
            String event = normalize(entry.event());
            String detail = normalize(entry.detail());
            if (event.contains("completed")) {
                completed++;
            }
            if (event.contains("failed")) {
                failed++;
            }
            if (event.contains("blocked") || detail.contains("blocked")) {
                blocked++;
            }
            if (event.contains("retry") || detail.contains("retry")) {
                retry++;
            }
            long duration = parseLong(detail, "duration", -1L);
            if (duration < 0L) {
                duration = parseLong(detail, "ticks", -1L);
            }
            if (duration >= 0L) {
                totalDuration += duration;
                durationSamples++;
            }
            double expected = parseDouble(detail, "expected", -1.0D);
            double actual = parseDouble(detail, "actual", duration >= 0L ? duration : -1.0D);
            if (expected > 0.0D && actual > 0.0D) {
                totalEfficiency += clamp(expected / actual);
                efficiencySamples++;
            }
        }
        double successRate = (completed + failed) == 0L ? 0.0D : completed / (double) (completed + failed);
        return new ExecutionStats(
            trimmed.size(),
            completed,
            failed,
            blocked,
            retry,
            durationSamples == 0L ? 0L : Math.round(totalDuration / (double) durationSamples),
            successRate,
            efficiencySamples == 0 ? successRate : totalEfficiency / efficiencySamples
        );
    }

    public record ExecutionStats(
        int sampleCount,
        long completedCount,
        long failedCount,
        long blockedCount,
        long retryCount,
        long averageDurationTicks,
        double successRate,
        double averageEfficiency
    ) {
        static ExecutionStats empty() {
            return new ExecutionStats(0, 0L, 0L, 0L, 0L, 0L, 0.0D, 0.0D);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", clamp(value));
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static long parseLong(String detail, String key, long fallback) {
        String value = findValue(detail, key);
        if (value.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double parseDouble(String detail, String key, double fallback) {
        String value = findValue(detail, key);
        if (value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String findValue(String detail, String key) {
        if (detail == null || detail.isBlank() || key == null || key.isBlank()) {
            return "";
        }
        String prefix = key.toLowerCase(Locale.ROOT) + "=";
        for (String segment : detail.toLowerCase(Locale.ROOT).split(":")) {
            if (segment.startsWith(prefix)) {
                return segment.substring(prefix.length());
            }
        }
        return "";
    }
}
