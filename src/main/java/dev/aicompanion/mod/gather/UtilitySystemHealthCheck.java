package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class UtilitySystemHealthCheck {
    static final double ERROR_RATE_THRESHOLD = 0.1D;
    static final double RESPONSE_TIME_THRESHOLD_MS = 5.0D;
    static final int PROFILE_INTERVAL = 100;
    static final double SLOW_THRESHOLD_MS = 2.0D;
    static final int ERROR_SPIKE_THRESHOLD = 10;
    static final int DISABLE_DURATION_TICKS = 1200;
    static final int RECOVERY_CHECK_INTERVAL = 600;

    private final Map<String, Double> latestRuntimeMs = new LinkedHashMap<>();
    private final Map<String, Integer> errorCounts = new LinkedHashMap<>();
    private final Map<String, Long> disabledUntilTick = new LinkedHashMap<>();

    String check(int activeUtilities, int failedUtilities, int queuedTasks) {
        String status;
        if (failedUtilities >= Math.max(1, activeUtilities)) {
            status = "critical";
        } else if (failedUtilities > 0 || queuedTasks > activeUtilities) {
            status = "warning";
        } else {
            status = "healthy";
        }
        return emitCode(status, getUptime(activeUtilities - failedUtilities, activeUtilities));
    }

    int getUptime(int active, int total) {
        if (total <= 0) {
            return active > 0 ? 100 : 0;
        }
        return (int) Math.min(100L, Math.round(((double) Math.max(0, active) / (double) total) * 100.0D));
    }

    String getRecommendation(String status) {
        String normalized = status == null ? "" : status;
        return switch (normalized) {
            case "critical" -> "utility:recommendation:reset_queue";
            case "warning" -> "utility:recommendation:inspect_failures";
            default -> "utility:recommendation:maintain";
        };
    }

    String emitCode(String status, int uptime) {
        return "utility:health:status=" + (status == null || status.isBlank() ? "healthy" : status)
            + ":uptime=" + Math.max(0, uptime);
    }

    String emitCode(int failures, int queuedActions, boolean sustainable) {
        String grade;
        double errorRate = queuedActions <= 0 ? failures : (double) Math.max(0, failures) / (double) queuedActions;
        if (failures >= 3 || !sustainable || errorRate > ERROR_RATE_THRESHOLD) {
            grade = "watch";
        } else {
            grade = "stable";
        }
        return "utility:health:grade="
            + grade
            + ":queue="
            + Math.max(0, queuedActions);
    }

    void recordControllerTick(String system, double runtimeMs, boolean failed, long currentTick) {
        String normalizedSystem = normalizeSystem(system);
        this.latestRuntimeMs.put(normalizedSystem, Math.max(0.0D, runtimeMs));
        if (failed) {
            int nextErrors = this.errorCounts.getOrDefault(normalizedSystem, 0) + 1;
            this.errorCounts.put(normalizedSystem, nextErrors);
            if (nextErrors >= ERROR_SPIKE_THRESHOLD) {
                this.disabledUntilTick.put(normalizedSystem, Math.max(0L, currentTick) + DISABLE_DURATION_TICKS);
            }
        } else if (this.errorCounts.containsKey(normalizedSystem)) {
            this.errorCounts.put(normalizedSystem, Math.max(0, this.errorCounts.get(normalizedSystem) - 1));
        }
        if (Math.floorMod(currentTick, RECOVERY_CHECK_INTERVAL) == 0) {
            recoverReadySystems(currentTick);
        }
    }

    void observeControllerState(String system, double runtimeMs, int currentErrors, long currentTick) {
        String normalizedSystem = normalizeSystem(system);
        int safeErrors = Math.max(0, currentErrors);
        this.latestRuntimeMs.put(normalizedSystem, Math.max(0.0D, runtimeMs));
        this.errorCounts.put(normalizedSystem, safeErrors);
        if (safeErrors >= ERROR_SPIKE_THRESHOLD) {
            this.disabledUntilTick.put(normalizedSystem, Math.max(0L, currentTick) + DISABLE_DURATION_TICKS);
        } else if (safeErrors == 0 && this.disabledUntilTick.getOrDefault(normalizedSystem, 0L) <= Math.max(0L, currentTick)) {
            this.disabledUntilTick.remove(normalizedSystem);
        }
        if (Math.floorMod(currentTick, RECOVERY_CHECK_INTERVAL) == 0) {
            recoverReadySystems(currentTick);
        }
    }

    boolean isTemporarilyDisabled(String system, long currentTick) {
        long disabledUntil = this.disabledUntilTick.getOrDefault(normalizeSystem(system), 0L);
        return disabledUntil > Math.max(0L, currentTick);
    }

    Map<String, Integer> snapshotErrors() {
        return Map.copyOf(this.errorCounts);
    }

    Map<String, Double> snapshotRuntimeMs() {
        return Map.copyOf(this.latestRuntimeMs);
    }

    String emitUnifiedCode(Map<String, String> statusBySystem, boolean survivalHealthy) {
        Map<String, String> safeStatuses = statusBySystem == null ? Map.of() : statusBySystem;
        int degraded = 0;
        int disabled = 0;
        int highestErrors = 0;
        String noisiestSystem = "none";
        double slowest = 0.0D;
        String slowestSystem = "none";
        for (Map.Entry<String, String> entry : safeStatuses.entrySet()) {
            String normalizedSystem = normalizeSystem(entry.getKey());
            String value = entry.getValue();
            if (isDegradedStatus(value)) {
                degraded++;
            }
            if (this.disabledUntilTick.getOrDefault(normalizedSystem, 0L) > 0L) {
                disabled++;
            }
            int errors = this.errorCounts.getOrDefault(normalizedSystem, 0);
            if (errors >= highestErrors) {
                highestErrors = errors;
                noisiestSystem = normalizedSystem;
            }
            double runtime = this.latestRuntimeMs.getOrDefault(normalizedSystem, 0.0D);
            if (runtime >= slowest) {
                slowest = runtime;
                slowestSystem = normalizedSystem;
            }
        }
        String action = disabled > 0
            ? "recover"
            : slowest > SLOW_THRESHOLD_MS
                ? "throttle"
                : degraded > 0 || highestErrors > 0
                    ? "stabilize"
                    : "maintain";
        return "utility:health:systems="
            + safeStatuses.size()
            + ":degraded="
            + degraded
            + ":disabled="
            + disabled
            + ":slowest="
            + slowestSystem
            + ":slow_ms="
            + String.format(java.util.Locale.ROOT, "%.2f", slowest)
            + ":errors="
            + highestErrors
            + ":noisy="
            + noisiestSystem
            + ":survival="
            + survivalHealthy
            + ":action="
            + action;
    }

    private boolean isDegradedStatus(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        return normalized.contains("watch")
            || normalized.contains("critical")
            || normalized.contains("degraded")
            || normalized.contains("error")
            || normalized.contains("failure")
            || normalized.contains("failed")
            || normalized.contains("invalid")
            || normalized.contains("missing")
            || normalized.contains("no_target")
            || normalized.contains("unsafe")
            || normalized.contains("blocked")
            || normalized.contains("low")
            || normalized.contains(":safe=false");
    }

    private void recoverReadySystems(long currentTick) {
        this.disabledUntilTick.entrySet().removeIf(entry -> entry.getValue() <= Math.max(0L, currentTick));
    }

    private String normalizeSystem(String system) {
        return system == null || system.isBlank() ? "utility" : system.toLowerCase(java.util.Locale.ROOT);
    }
}
