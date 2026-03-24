package dev.aicompanion.mod.task.multitask;

import java.util.Map;
import java.util.Optional;

public final class StarvationPreventionGuard {
    public static final int STARVATION_THRESHOLD_TICKS = 6000;

    public Optional<String> checkStarvation(Map<String, Long> taskLastRunTick, long currentTick) {
        if (taskLastRunTick == null || taskLastRunTick.isEmpty()) {
            return Optional.empty();
        }
        long safeCurrentTick = Math.max(0L, currentTick);
        return taskLastRunTick.entrySet().stream()
            .filter(entry -> safeCurrentTick - Math.max(0L, entry.getValue()) >= STARVATION_THRESHOLD_TICKS)
            .map(entry -> "task:starvation:task=" + entry.getKey())
            .findFirst();
    }
}
