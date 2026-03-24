package dev.aicompanion.mod.task.quality;

import java.util.List;
import java.util.Map;

public final class QualityReportGenerator {
    public static final int REPORT_MAX_ALERTS = 5;

    public String generateReport(Map<String, Float> scores, List<QualityAlert> alerts, TrendDirection trend) {
        int overall = new OverallQualityScore().calculateOverall(scores);
        int alertCount = alerts == null ? 0 : Math.min(REPORT_MAX_ALERTS, alerts.size());
        TrendDirection safeTrend = trend == null ? TrendDirection.STABLE : trend;
        return "quality:report:overall=" + overall + ":alerts=" + alertCount + ":trend=" + safeTrend.name().toLowerCase(java.util.Locale.ROOT);
    }
}
