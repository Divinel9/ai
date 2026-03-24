package dev.aicompanion.mod.task.scheduler;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;

public final class BufferTimeAllocator {
    private static final double DEFAULT_BUFFER_RATIO = 0.2D;
    private static final int ESTIMATION_HISTORY_SIZE = 10;
    public static final int MIN_BUFFER_TICKS = 20;
    private static final int HIGH_PRIORITY_BONUS = 30;
    private static final int CRITICAL_PRIORITY_BONUS = 60;
    private final java.util.Map<String, java.util.ArrayDeque<Long>> history = new java.util.LinkedHashMap<>();

    public int allocateBuffer(CompanionTask task, float riskFactor) {
        int base = MIN_BUFFER_TICKS;
        int riskAdjusted = Math.max(0, Math.round(Math.max(0.0F, riskFactor) * 100.0F));
        TaskPriority priority = task == null ? TaskPriority.NORMAL : task.priority();
        int priorityBonus = switch (priority) {
            case CRITICAL -> CRITICAL_PRIORITY_BONUS;
            case HIGH -> HIGH_PRIORITY_BONUS;
            default -> 0;
        };
        return base + riskAdjusted + priorityBonus;
    }

    public long allocateBuffer(CompanionTask task, long estimateTicks) {
        long safeEstimate = Math.max(0L, estimateTicks);
        long historicalAverage = task == null ? safeEstimate : average(task.actionId()).orElse(safeEstimate);
        long baseline = Math.max(safeEstimate, historicalAverage);
        long buffer = Math.max(MIN_BUFFER_TICKS, Math.round(baseline * DEFAULT_BUFFER_RATIO));
        if (task != null && task.priority() == TaskPriority.CRITICAL) {
            buffer += CRITICAL_PRIORITY_BONUS;
        } else if (task != null && task.priority() == TaskPriority.HIGH) {
            buffer += HIGH_PRIORITY_BONUS;
        }
        return baseline + buffer;
    }

    public void recordActual(String actionId, long ticks) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        java.util.ArrayDeque<Long> samples = this.history.computeIfAbsent(actionId, ignored -> new java.util.ArrayDeque<>());
        samples.addLast(Math.max(0L, ticks));
        while (samples.size() > ESTIMATION_HISTORY_SIZE) {
            samples.removeFirst();
        }
    }

    private java.util.OptionalLong average(String actionId) {
        java.util.ArrayDeque<Long> samples = this.history.get(actionId);
        if (samples == null || samples.isEmpty()) {
            return java.util.OptionalLong.empty();
        }
        return java.util.OptionalLong.of(Math.round(samples.stream().mapToLong(Long::longValue).average().orElse(0.0D)));
    }
}
