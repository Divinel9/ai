package dev.aicompanion.mod.task.planning;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Locale;

public final class TaskOutputSpec {
    public static final int OUTPUT_TOLERANCE_PERCENT = 5;
    private static final String EXPECTED_OUTPUT_TYPE_KEY = "expected_output_type";
    private static final String EXPECTED_MIN_OUTPUT_KEY = "expected_min_output";
    private static final String EXPECTED_STATUS_PREFIX_KEY = "expected_status_prefix";

    public boolean validateOutput(CompanionTask task, TaskResult result) {
        if (task == null || result == null || result.statusCode().isBlank()) {
            return false;
        }
        String expectedType = readExpectedOutputType(task.params(), task.actionId());
        if (!expectedType.isBlank() && !expectedType.equals(result.outputType())) {
            return false;
        }
        String expectedPrefix = readExpectedStatusPrefix(task.params());
        if (!expectedPrefix.isBlank() && !result.statusCode().startsWith(expectedPrefix)) {
            return false;
        }
        int minimum = readExpectedMinimum(task.params(), task.actionId());
        int tolerance = Math.max(0, Math.round(minimum * (OUTPUT_TOLERANCE_PERCENT / 100.0F)));
        return result.producedCount() + tolerance >= minimum;
    }

    private static String readExpectedOutputType(JsonObject params, String actionId) {
        if (params != null && params.has(EXPECTED_OUTPUT_TYPE_KEY)) {
            return params.get(EXPECTED_OUTPUT_TYPE_KEY).getAsString().trim().toLowerCase(Locale.ROOT);
        }
        String normalized = actionId == null ? "" : actionId.toLowerCase(Locale.ROOT);
        if (normalized.contains("mine") || normalized.contains("dig")) {
            return "ore";
        }
        if (normalized.contains("build")) {
            return "placement";
        }
        return "";
    }

    private static int readExpectedMinimum(JsonObject params, String actionId) {
        if (params != null && params.has(EXPECTED_MIN_OUTPUT_KEY)) {
            return Math.max(0, params.get(EXPECTED_MIN_OUTPUT_KEY).getAsInt());
        }
        String normalized = actionId == null ? "" : actionId.toLowerCase(Locale.ROOT);
        if (normalized.contains("mine") || normalized.contains("dig") || normalized.contains("gather")) {
            return 1;
        }
        if (normalized.contains("build")) {
            return 1;
        }
        return 0;
    }

    private static String readExpectedStatusPrefix(JsonObject params) {
        if (params == null || !params.has(EXPECTED_STATUS_PREFIX_KEY)) {
            return "";
        }
        return params.get(EXPECTED_STATUS_PREFIX_KEY).getAsString().trim().toLowerCase(Locale.ROOT);
    }

    public record TaskResult(String statusCode, String outputType, int producedCount) {
        public TaskResult {
            statusCode = statusCode == null ? "" : statusCode.trim().toLowerCase(Locale.ROOT);
            outputType = outputType == null ? "" : outputType.trim().toLowerCase(Locale.ROOT);
            producedCount = Math.max(0, producedCount);
        }
    }
}
