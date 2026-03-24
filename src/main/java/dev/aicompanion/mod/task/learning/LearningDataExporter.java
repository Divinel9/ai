package dev.aicompanion.mod.task.learning;

import java.util.LinkedHashMap;
import java.util.Map;

public final class LearningDataExporter {
    private static final double RESOURCE_CLEANUP_TIMEOUT_MS = 5000.0D;
    private static final int MAX_OPEN_RESOURCES = 5;
    private static final boolean CLEANUP_ON_ERROR = true;

    public String exportJson(TaskSuccessTracker tracker, LearningReporter reporter) {
        String status = reporter == null ? "learning:report:tracked_types=0:total_samples=0:avg_success=0" : reporter.generateStatus(tracker);
        try (java.io.StringWriter writer = new java.io.StringWriter(); java.io.BufferedWriter buffered = new java.io.BufferedWriter(writer)) {
            buffered.write("{\"status\":\"");
            buffered.write(status.replace("\"", "\\\""));
            buffered.write("\"}");
            buffered.flush();
            return writer.toString();
        } catch (java.io.IOException exception) {
            return CLEANUP_ON_ERROR ? "{\"status\":\"learning:report:tracked_types=0:total_samples=0:avg_success=0\"}" : "{}";
        }
    }

    public Map<String, Object> exportData(Map<String, Object> learnedData) {
        if (learnedData == null || learnedData.isEmpty()) {
            return Map.of();
        }
        return Map.copyOf(filterSensitive(learnedData));
    }

    public int getExportSize(Map<String, Object> data) {
        return data == null ? 0 : data.size();
    }

    public Map<String, Object> filterSensitive(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getKey() == null || entry.getKey().startsWith("secret")) {
                continue;
            }
            filtered.put(entry.getKey(), entry.getValue());
        }
        return filtered;
    }

    public boolean withinResourceBudget(int openResources, double elapsedMs) {
        return openResources <= MAX_OPEN_RESOURCES && elapsedMs <= RESOURCE_CLEANUP_TIMEOUT_MS;
    }
}
