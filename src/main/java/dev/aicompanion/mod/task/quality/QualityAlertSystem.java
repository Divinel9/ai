package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class QualityAlertSystem {
    public static final int ALERT_COOLDOWN_TICKS = 6000;
    private static final float CRITICAL_GAP = 0.20f;

    public List<QualityAlert> checkAlerts(Map<String, Float> currentScores, Map<String, Float> thresholds) {
        if (currentScores == null || currentScores.isEmpty() || thresholds == null || thresholds.isEmpty()) {
            return List.of();
        }
        List<QualityAlert> alerts = new ArrayList<>();
        for (Map.Entry<String, Float> entry : thresholds.entrySet()) {
            String metricName = normalize(entry.getKey());
            float threshold = sanitize(entry.getValue());
            float score = sanitize(currentScores.get(metricName));
            if (score >= threshold) {
                continue;
            }
            float gap = threshold - score;
            String severity = gap >= CRITICAL_GAP ? "critical" : "warning";
            alerts.add(
                new QualityAlert(
                    metricName,
                    score,
                    threshold,
                    severity,
                    "quality:alert:metric="
                        + metricName
                        + ":severity="
                        + severity
                        + ":score="
                        + Math.round(score * 100.0f)
                )
            );
        }
        return List.copyOf(alerts);
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, Math.min(1.0f, value));
    }

    private static String normalize(String value) {
        return value == null ? "unknown" : value.trim().toLowerCase(Locale.ROOT);
    }
}
