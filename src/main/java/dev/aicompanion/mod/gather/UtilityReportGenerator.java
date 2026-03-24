package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class UtilityReportGenerator {
    static final String UTILITY_REPORT_OK = "utility.report.ok";
    static final String UTILITY_REPORT_WATCH = "utility.report.watch";
    static final int REPORT_CATEGORIES = 8;
    static final int SYSTEM_REPORTS_COUNT = 4;
    static final int SUMMARY_MAX_ITEMS = 20;

    String generateReport(Map<String, Object> systemStatus) {
        Map<String, Object> safeStatus = systemStatus == null ? Map.of() : systemStatus;
        long degraded = safeStatus.values().stream()
            .filter(this::isDegradedStatus)
            .count();
        return "utility:report:systems="
            + safeStatus.size()
            + ":status="
            + (degraded > 0 ? UTILITY_REPORT_WATCH : UTILITY_REPORT_OK);
    }

    String generateUnifiedReport(String farmingReport, String animalReport, String tradeReport, String utilityReport) {
        Map<String, Object> reports = new LinkedHashMap<>();
        reports.put("farming", farmingReport == null ? "" : farmingReport);
        reports.put("animal", animalReport == null ? "" : animalReport);
        reports.put("trade", tradeReport == null ? "" : tradeReport);
        reports.put("utility", utilityReport == null ? "" : utilityReport);
        long degraded = reports.values().stream()
            .filter(this::isDegradedStatus)
            .count();
        return "utility:report:systems="
            + SYSTEM_REPORTS_COUNT
            + ":degraded="
            + degraded
            + ":summary="
            + Math.min(SUMMARY_MAX_ITEMS, reports.size())
            + ":status="
            + (degraded > 0 ? UTILITY_REPORT_WATCH : UTILITY_REPORT_OK);
    }

    private boolean isDegradedStatus(Object value) {
        if (value == null) {
            return false;
        }
        String normalized = value.toString().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return false;
        }
        return normalized.contains("false")
            || normalized.contains("failed")
            || normalized.contains("failure")
            || normalized.contains("error")
            || normalized.contains("watch")
            || normalized.contains("degraded")
            || normalized.contains("unsafe")
            || normalized.contains("blocked")
            || normalized.contains("missing")
            || normalized.contains("no_target")
            || normalized.contains("invalid")
            || normalized.contains("low")
            || normalized.contains(":safe=false")
            || normalized.contains(":status=" + UTILITY_REPORT_WATCH);
    }
}
