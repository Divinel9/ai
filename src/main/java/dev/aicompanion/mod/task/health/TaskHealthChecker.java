package dev.aicompanion.mod.task.health;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class TaskHealthChecker {
    private static final long ABNORMAL_IDLE_TICKS = 600L;
    private static final int LOOP_DETECT_SAME_POS_COUNT = 50;
    private static final boolean AUTO_RESET_ENABLED = true;
    private static final long REPEAT_WINDOW_TICKS = 600L;
    private static final int REPEAT_THRESHOLD = 5;
    private static final long BLOCK_DURATION_TICKS = 1200L;
    private static final long DIAGNOSTIC_INTERVAL_TICKS = 6000L;
    private static final int SUBSYSTEM_COUNT = 4;
    private static final double HEALTHY_THRESHOLD = 0.8D;
    private static final long STALL_DETECTION_TICKS = 600L;
    private static final int LOOP_DETECTION_THRESHOLD = 5;
    private final Map<String, Deque<Long>> repeatFailures = new LinkedHashMap<>();
    private final Map<String, Long> blockedUntil = new LinkedHashMap<>();

    public String check(int queueSize, double failureRate, long averageWaitTicks) {
        String status = "healthy";
        if (queueSize > 15 || failureRate > 0.5D || averageWaitTicks > 1000L) {
            status = "degraded";
        }
        if (queueSize > 20 || failureRate > 0.8D || averageWaitTicks > 2000L) {
            status = "critical";
        }
        return "task:health:status=" + status
            + ":queue=" + Math.max(0, queueSize)
            + ":failure_rate=" + String.format(java.util.Locale.ROOT, "%.2f", failureRate)
            + ":avg_wait=" + Math.max(0L, averageWaitTicks);
    }

    public String getHealthStatus(int queueSize, int failed) {
        if (queueSize > 20 || failed > 10) {
            return "CRITICAL";
        }
        if (queueSize > 10 || failed > 3) {
            return "WARNING";
        }
        return "HEALTHY";
    }

    public String recommend(String status) {
        String normalized = status == null ? "healthy" : status.toLowerCase();
        return switch (normalized) {
            case "critical" -> "task:health:recommend=drain_queue";
            case "warning" -> "task:health:recommend=rebalance";
            default -> "task:health:recommend=none";
        };
    }

    public boolean isStalled(long noProgressTicks) {
        return noProgressTicks >= STALL_DETECTION_TICKS;
    }

    public boolean isLooping(java.util.List<String> recentActions) {
        if (recentActions == null || recentActions.size() < LOOP_DETECTION_THRESHOLD) {
            return false;
        }
        String last = recentActions.get(recentActions.size() - 1);
        for (int index = recentActions.size() - LOOP_DETECTION_THRESHOLD; index < recentActions.size(); index++) {
            if (!java.util.Objects.equals(last, recentActions.get(index))) {
                return false;
            }
        }
        return true;
    }

    public boolean shouldAutoReset(long noProgressTicks, int samePositionCount) {
        return AUTO_RESET_ENABLED
            && (Math.max(0L, noProgressTicks) >= ABNORMAL_IDLE_TICKS || Math.max(0, samePositionCount) >= LOOP_DETECT_SAME_POS_COUNT);
    }

    public String recoveryAction(long noProgressTicks, int samePositionCount) {
        if (!shouldAutoReset(noProgressTicks, samePositionCount)) {
            return "task:health:recover=none";
        }
        String reason = Math.max(0L, noProgressTicks) >= ABNORMAL_IDLE_TICKS ? "abnormal_idle" : "loop_detected";
        return "task:health:recover=reset_state:reason=" + reason;
    }

    public void recordTaskFailure(String actionId, long currentTick) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        long safeTick = Math.max(0L, currentTick);
        Deque<Long> history = this.repeatFailures.computeIfAbsent(actionId, ignored -> new ArrayDeque<>());
        history.addLast(safeTick);
        trimRepeatWindow(history, safeTick);
        if (history.size() >= REPEAT_THRESHOLD) {
            this.blockedUntil.put(actionId, safeTick + BLOCK_DURATION_TICKS);
        }
    }

    public boolean shouldBlockRepeatedTask(String actionId, long currentTick) {
        if (actionId == null || actionId.isBlank()) {
            return false;
        }
        long blockedTick = this.blockedUntil.getOrDefault(actionId, Long.MIN_VALUE);
        if (blockedTick == Long.MIN_VALUE) {
            return false;
        }
        if (Math.max(0L, currentTick) >= blockedTick) {
            this.blockedUntil.remove(actionId);
            this.repeatFailures.remove(actionId);
            return false;
        }
        return true;
    }

    public boolean isOscillatingLoop(List<String> recentPositions) {
        if (recentPositions == null || recentPositions.size() < 4) {
            return false;
        }
        int size = recentPositions.size();
        String first = recentPositions.get(size - 4);
        String second = recentPositions.get(size - 3);
        String third = recentPositions.get(size - 2);
        String fourth = recentPositions.get(size - 1);
        return !Objects.equals(first, second)
            && Objects.equals(first, third)
            && Objects.equals(second, fourth);
    }

    public boolean shouldRunDiagnostics(long currentTick) {
        return currentTick >= 0L && currentTick % DIAGNOSTIC_INTERVAL_TICKS == 0L;
    }

    public String diagnosticReport(Map<String, Boolean> subsystemStates) {
        double health = subsystemHealth(subsystemStates);
        String status = health >= HEALTHY_THRESHOLD ? "healthy" : "degraded";
        return "task:health:diagnostic:status=" + status
            + ":score=" + String.format(java.util.Locale.ROOT, "%.2f", health)
            + ":subsystems=" + SUBSYSTEM_COUNT;
    }

    public double subsystemHealth(Map<String, Boolean> subsystemStates) {
        if (subsystemStates == null || subsystemStates.isEmpty()) {
            return 0.0D;
        }
        long healthy = subsystemStates.values().stream().filter(Boolean.TRUE::equals).count();
        return Math.min(1.0D, healthy / (double) Math.max(1, SUBSYSTEM_COUNT));
    }

    private void trimRepeatWindow(Deque<Long> history, long currentTick) {
        while (!history.isEmpty() && currentTick - history.peekFirst() > REPEAT_WINDOW_TICKS) {
            history.removeFirst();
        }
    }
}
