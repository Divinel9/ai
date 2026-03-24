package dev.aicompanion.mod.task.monitoring;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.ArrayDeque;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class ExecutionMonitor {
    public static final int MONITOR_TICK_INTERVAL = 20;
    private static final long COMMAND_COOLDOWN_TICKS = 10L;
    private static final int SPAM_THRESHOLD = 5;
    private static final long SPAM_BLOCK_DURATION_TICKS = 200L;
    private static final double SLOW_THRESHOLD_MS = 2.0D;
    private static final double TICK_BUDGET_MS = 5.0D;
    private static final double MEMORY_LIMIT_MB = 100.0D;
    private static final double AUTO_THROTTLE_THRESHOLD = 0.8D;
    private static final int PROFILE_WINDOW_SIZE = 100;
    private final ArrayDeque<Double> timings = new ArrayDeque<>();
    private final Map<UUID, Long> lastCommandTick = new LinkedHashMap<>();
    private final Map<UUID, Integer> spamCounts = new LinkedHashMap<>();
    private final Map<UUID, Long> blockedUntil = new LinkedHashMap<>();

    public ExecutionState monitor(PlanDag dag, long currentTick) {
        if (dag == null || dag.nodes().isEmpty()) {
            return new ExecutionState("idle", 0, 0, currentTick);
        }
        return new ExecutionState("running", dag.nodes().size(), dag.edges().size(), currentTick);
    }

    public void recordNanos(long elapsedNanos) {
        double millis = Math.max(0.0D, elapsedNanos / 1_000_000.0D);
        this.timings.addLast(millis);
        while (this.timings.size() > PROFILE_WINDOW_SIZE) {
            this.timings.removeFirst();
        }
    }

    public boolean isSlow() {
        return this.timings.stream().mapToDouble(Double::doubleValue).average().orElse(0.0D) >= SLOW_THRESHOLD_MS;
    }

    public boolean allowCommand(UUID playerId, long currentTick) {
        if (playerId == null) {
            return true;
        }
        long blockedTick = this.blockedUntil.getOrDefault(playerId, Long.MIN_VALUE / 4L);
        if (currentTick < blockedTick) {
            return false;
        }
        long lastTick = this.lastCommandTick.getOrDefault(playerId, Long.MIN_VALUE / 4L);
        if (currentTick - lastTick < COMMAND_COOLDOWN_TICKS) {
            int spam = this.spamCounts.getOrDefault(playerId, 0) + 1;
            this.spamCounts.put(playerId, spam);
            if (spam >= SPAM_THRESHOLD) {
                this.blockedUntil.put(playerId, currentTick + SPAM_BLOCK_DURATION_TICKS);
            }
            this.lastCommandTick.put(playerId, currentTick);
            return false;
        }
        this.lastCommandTick.put(playerId, currentTick);
        this.spamCounts.put(playerId, 0);
        return true;
    }

    public boolean isOverBudget() {
        return this.timings.stream().mapToDouble(Double::doubleValue).average().orElse(0.0D) > TICK_BUDGET_MS;
    }

    public boolean isMemoryCritical(double usedMb) {
        return usedMb >= MEMORY_LIMIT_MB;
    }

    public boolean shouldAutoThrottle(double usedMb) {
        double average = this.timings.stream().mapToDouble(Double::doubleValue).average().orElse(0.0D);
        double tickRatio = TICK_BUDGET_MS <= 0.0D ? 0.0D : average / TICK_BUDGET_MS;
        double memoryRatio = MEMORY_LIMIT_MB <= 0.0D ? 0.0D : Math.max(0.0D, usedMb) / MEMORY_LIMIT_MB;
        return Math.max(tickRatio, memoryRatio) >= AUTO_THROTTLE_THRESHOLD;
    }

    public record ExecutionState(String phase, int activeNodes, int edgeCount, long observedTick) {
        public ExecutionState {
            phase = phase == null || phase.isBlank() ? "idle" : phase;
            activeNodes = Math.max(0, activeNodes);
            edgeCount = Math.max(0, edgeCount);
            observedTick = Math.max(0L, observedTick);
        }

        public String toStatusCode() {
            return "task:execution:phase=" + this.phase
                + ":nodes=" + this.activeNodes
                + ":edges=" + this.edgeCount
                + ":tick=" + this.observedTick;
        }
    }
}
