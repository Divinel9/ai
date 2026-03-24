package dev.aicompanion.mod.task.learning;

import java.util.Locale;
import java.util.Optional;

public final class AnomalyDetector {
    static final double ANOMALY_THRESHOLD = 0.3D;

    public Optional<String> checkAnomaly(String actionId, double currentRate, double historicalRate) {
        double delta = historicalRate - currentRate;
        if (delta > ANOMALY_THRESHOLD) {
            return Optional.of("learning:anomaly:" + actionId + ":rate_drop=" + String.format(Locale.ROOT, "%.2f", delta));
        }
        return Optional.empty();
    }

    public String detect(double value, double mean, double stdDev) {
        if (!isAnomaly(value, mean, stdDev)) {
            return "learning:anomaly:none";
        }
        return "learning:anomaly:type=" + getAnomalyType(value, mean)
            + ":severity=" + getSeverity(Math.abs(value - mean));
    }

    public boolean isAnomaly(double value, double mean, double stdDev) {
        double safeStdDev = Math.max(0.0D, stdDev);
        if (safeStdDev <= 0.0D) {
            return false;
        }
        return Math.abs(value - mean) >= (safeStdDev * 2.0D);
    }

    public String getAnomalyType(double value, double mean) {
        return value >= mean ? "HIGH" : "LOW";
    }

    public String getSeverity(double deviation) {
        if (deviation >= 2.0D) {
            return "critical";
        }
        if (deviation >= 1.0D) {
            return "warning";
        }
        return "minor";
    }
}
