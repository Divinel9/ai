package dev.aicompanion.mod.task.multitask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TimeoutEnforcer {
    public static final int DEFAULT_TIMEOUT_TICKS = 6000;

    public List<String> enforceTimeouts(Map<String, Long> taskStartTicks, Map<String, Long> taskTimeouts, long currentTick) {
        if (taskStartTicks == null || taskStartTicks.isEmpty()) {
            return List.of();
        }
        long safeCurrentTick = Math.max(0L, currentTick);
        List<String> timedOut = new ArrayList<>();
        for (Map.Entry<String, Long> entry : taskStartTicks.entrySet()) {
            long start = Math.max(0L, entry.getValue());
            long timeout = taskTimeouts == null ? DEFAULT_TIMEOUT_TICKS : Math.max(1L, taskTimeouts.getOrDefault(entry.getKey(), (long) DEFAULT_TIMEOUT_TICKS));
            if (safeCurrentTick - start >= timeout) {
                timedOut.add(entry.getKey());
            }
        }
        return List.copyOf(timedOut);
    }
}
