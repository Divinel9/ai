package dev.aicompanion.mod.task.quality;

import java.util.Locale;

public record QualityAlert(String metricName, float score, float threshold, String severity, String statusCode) {
    public QualityAlert {
        metricName = normalize(metricName);
        score = sanitize(score);
        threshold = sanitize(threshold);
        severity = normalize(severity);
        statusCode = statusCode == null ? "" : statusCode;
    }

    private static float sanitize(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static String normalize(String value) {
        return value == null ? "unknown" : value.trim().toLowerCase(Locale.ROOT);
    }
}
