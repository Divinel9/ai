package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class UtilityBatchProcessor {
    static final int BATCH_MAX_CONCURRENT = 3;
    static final int BATCH_MAX_SIZE = 64;

    String processBatch(List<String> tasks, int maxConcurrent) {
        List<String> safeTasks = tasks == null ? List.of() : tasks.stream().map(this::normalize).limit(BATCH_MAX_SIZE).toList();
        String first = safeTasks.isEmpty() ? "none" : safeTasks.getFirst();
        return "utility:batch:tasks=" + safeTasks.size() + ":concurrent=" + Math.min(BATCH_MAX_CONCURRENT, Math.max(1, maxConcurrent)) + ":first=" + first;
    }

    String processBatch(List<String> tasks, int maxConcurrent, String currentAction, int failureCount, String context) {
        List<String> safeTasks = tasks == null ? List.of() : tasks.stream().map(this::normalize).limit(BATCH_MAX_SIZE).toList();
        String first = safeTasks.isEmpty() ? "none" : safeTasks.getFirst();
        String normalizedAction = normalize(currentAction);
        String normalizedContext = normalize(context);
        int pressure = Math.max(0, failureCount);
        int concurrency = resolveConcurrency(maxConcurrent, pressure, normalizedContext);
        return "utility:batch:tasks="
            + safeTasks.size()
            + ":concurrent="
            + concurrency
            + ":first="
            + first
            + ":mode="
            + batchMode(normalizedAction, pressure, normalizedContext)
            + ":focus="
            + batchFocus(normalizedAction, normalizedContext);
    }

    private int resolveConcurrency(int maxConcurrent, int pressure, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return 1;
        }
        if (pressure >= 3) {
            return Math.min(2, Math.min(BATCH_MAX_CONCURRENT, Math.max(1, maxConcurrent)));
        }
        return Math.min(BATCH_MAX_CONCURRENT, Math.max(1, maxConcurrent));
    }

    private String batchMode(String action, int pressure, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "serial_recovery";
        }
        if (pressure >= 3 || containsAny(context, "failure", "failed", "error", "invalid")) {
            return "guarded";
        }
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "smelt", "furnace")) {
            return "supply_chain";
        }
        return "parallel";
    }

    private String batchFocus(String action, String context) {
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            return "sleep";
        }
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "smelt", "furnace")) {
            return "fuel";
        }
        if ("toggle_block".equals(action) || "ring_bell".equals(action) || containsAny(context, "redstone", "bell", "alarm")) {
            return "interaction";
        }
        return "general";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(Locale.ROOT);
    }
}
