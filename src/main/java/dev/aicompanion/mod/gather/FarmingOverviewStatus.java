package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class FarmingOverviewStatus {
    static final String STATUS_HEALTHY = "farm.status.healthy";
    static final double HEALTH_GOOD_THRESHOLD = 0.7D;
    private static final String STATUS_NEEDS_ATTENTION = "farm.status.needs_attention";

    record Overview(String statusCode, int fieldCount, int totalArea, int harvestWaiting, int securityIssues) {}

    private final Map<String, Integer> fieldAreas = new LinkedHashMap<>();
    private final Map<String, Integer> harvestWaitingByField = new LinkedHashMap<>();
    private final Map<String, Integer> securityIssuesByField = new LinkedHashMap<>();

    void registerFieldSnapshot(String fieldId, int area, int harvestWaiting, int securityIssues) {
        if (fieldId == null || fieldId.isBlank()) {
            return;
        }
        String normalized = fieldId.toLowerCase(java.util.Locale.ROOT);
        fieldAreas.put(normalized, Math.max(0, area));
        harvestWaitingByField.put(normalized, Math.max(0, harvestWaiting));
        securityIssuesByField.put(normalized, Math.max(0, securityIssues));
    }

    Overview generateOverview(List<String> fieldIds) {
        if (fieldIds == null || fieldIds.isEmpty()) {
            return new Overview(STATUS_HEALTHY, 0, 0, 0, 0);
        }
        int totalArea = 0;
        int harvestWaiting = 0;
        int securityIssues = 0;
        int count = 0;
        for (String fieldId : fieldIds) {
            if (fieldId == null || fieldId.isBlank()) {
                continue;
            }
            String normalized = fieldId.toLowerCase(java.util.Locale.ROOT);
            count++;
            totalArea += fieldAreas.getOrDefault(normalized, 0);
            harvestWaiting += harvestWaitingByField.getOrDefault(normalized, 0);
            securityIssues += securityIssuesByField.getOrDefault(normalized, 0);
        }
        String status = securityIssues == 0 ? STATUS_HEALTHY : STATUS_NEEDS_ATTENTION;
        return new Overview(status, count, totalArea, harvestWaiting, securityIssues);
    }

    String emitCode(Overview overview) {
        Overview normalized = overview == null ? new Overview(STATUS_HEALTHY, 0, 0, 0, 0) : overview;
        return "farm:overview:status=" + normalized.statusCode()
            + ":fields=" + normalized.fieldCount()
            + ":area=" + normalized.totalArea()
            + ":harvest_waiting=" + normalized.harvestWaiting()
            + ":security=" + normalized.securityIssues();
    }

    double healthRatio(Overview overview) {
        Overview safeOverview = overview == null ? new Overview(STATUS_HEALTHY, 0, 0, 0, 0) : overview;
        if (safeOverview.fieldCount() <= 0) {
            return 1.0D;
        }
        double securityPenalty = Math.min(1.0D, safeOverview.securityIssues() / (double) Math.max(1, safeOverview.fieldCount() * 4));
        double harvestPressure = Math.min(1.0D, safeOverview.harvestWaiting() / (double) Math.max(1, safeOverview.fieldCount() * 8));
        return Math.max(0.0D, 1.0D - ((securityPenalty * 0.6D) + (harvestPressure * 0.4D)));
    }
}
