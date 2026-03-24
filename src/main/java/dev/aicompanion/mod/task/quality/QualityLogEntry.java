package dev.aicompanion.mod.task.quality;

public record QualityLogEntry(long tick, String metric, float score, String statusCode) {
    public QualityLogEntry {
        tick = Math.max(0L, tick);
        metric = metric == null ? "unknown" : metric;
        score = Math.max(0.0f, Math.min(1.0f, score));
        statusCode = statusCode == null ? "" : statusCode;
    }
}
