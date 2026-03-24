package dev.aicompanion.mod.gather;

final class FarmingReportGenerator {
    static final String REPORT_STATUS_OK = "farm.report.ok";
    static final int REPORT_MAX_FIELDS = 10;
    static final int REPORT_REFRESH_INTERVAL = 1200;
    static final int SUMMARY_MAX_ITEMS = 8;

    record FarmingReport(String fieldId, int harvests, int totalYield, int efficiency, String status) {}

    FarmingReport generateReport(String fieldId, FarmingStatsCollector.FieldStats stats, int efficiency) {
        FarmingStatsCollector.FieldStats normalized = stats == null
            ? new FarmingStatsCollector.FieldStats(fieldId == null ? "field" : fieldId, 0, 0, 0L)
            : stats;
        String status = efficiency >= 80 ? REPORT_STATUS_OK : "farm.report.watch";
        return new FarmingReport(
            normalized.fieldId(),
            normalized.harvestCount(),
            normalized.totalYield(),
            Math.max(0, efficiency),
            status
        );
    }

    String generateReport(String fieldId) {
        String normalized = fieldId == null || fieldId.isBlank() ? "field" : fieldId.toLowerCase(java.util.Locale.ROOT);
        return "farm:report:field=" + normalized + ":status=" + REPORT_STATUS_OK;
    }

    String emitCode(FarmingReport report) {
        FarmingReport normalized = report == null ? new FarmingReport("field", 0, 0, 0, REPORT_STATUS_OK) : report;
        return "farm:report:field=" + normalized.fieldId()
            + ":harvests=" + normalized.harvests()
            + ":yield=" + normalized.totalYield()
            + ":efficiency=" + normalized.efficiency()
            + ":status=" + normalized.status();
    }

    String emitOverview(FarmingOverviewStatus.Overview overview, FarmingResourceBudget.ResourceBudget budget) {
        FarmingOverviewStatus.Overview safeOverview = overview == null
            ? new FarmingOverviewStatus.Overview("farm.status.healthy", 0, 0, 0, 0)
            : overview;
        int deficit = budget == null ? 0 : budget.deficit();
        return "farm:report:overview="
            + safeOverview.statusCode()
            + ":fields=" + safeOverview.fieldCount()
            + ":harvest=" + safeOverview.harvestWaiting()
            + ":deficit=" + deficit;
    }
}
