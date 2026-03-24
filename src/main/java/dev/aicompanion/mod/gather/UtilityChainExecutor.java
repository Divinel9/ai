package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class UtilityChainExecutor {
    static final int MAX_CHAIN_LENGTH = 5;

    List<String> execute(List<String> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        java.util.LinkedHashSet<String> normalized = new java.util.LinkedHashSet<>();
        for (String task : tasks) {
            String value = normalize(task);
            if (!"none".equals(value)) {
                normalized.add(value);
            }
            if (normalized.size() >= MAX_CHAIN_LENGTH) {
                break;
            }
        }
        return List.copyOf(normalized);
    }

    boolean canContinue(int currentIndex, int totalTasks, boolean lastSuccess) {
        return lastSuccess && currentIndex + 1 < Math.max(0, totalTasks);
    }

    int getProgress(int completed, int total) {
        if (total <= 0) {
            return completed > 0 ? 100 : 0;
        }
        return (int) Math.min(100L, Math.round(((double) Math.max(0, completed) / (double) total) * 100.0D));
    }

    String emitCode(int completed, int total, boolean success) {
        return "utility:chain:completed=" + Math.max(0, completed) + ":total=" + Math.max(0, total) + ":success=" + success;
    }

    String emitCode(String first, String second, boolean queued) {
        return "utility:chain:first=" + normalize(first) + ":second=" + normalize(second) + ":queued=" + queued;
    }

    String emitCode(String first, String second, boolean queued, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:chain:first=" + normalize(first)
            + ":second=" + normalize(second)
            + ":queued=" + queued
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + chainMode(normalizedContext, queued, failureCount)
            + ":focus=" + chainFocus(normalizedContext);
    }

    private String chainMode(String context, boolean queued, int failureCount) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "recovery";
        }
        if (Math.max(0, failureCount) >= 3 || containsAny(context, "failure", "failed", "error", "invalid")) {
            return "guarded";
        }
        return queued ? "queued" : "idle";
    }

    private String chainFocus(String context) {
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "fuel";
        }
        if (containsAny(context, "night", "sleep", "phantom")) {
            return "sleep";
        }
        if (containsAny(context, "redstone", "bell", "jukebox", "toggle")) {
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
