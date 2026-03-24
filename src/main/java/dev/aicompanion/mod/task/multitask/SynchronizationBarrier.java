package dev.aicompanion.mod.task.multitask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class SynchronizationBarrier {
    public static final int BARRIER_TIMEOUT_TICKS = 600;
    private final Map<String, Set<String>> waiters = new HashMap<>();

    public boolean awaitBarrier(String barrierId, String taskId, int requiredCount) {
        if (barrierId == null || barrierId.isBlank() || taskId == null || taskId.isBlank() || requiredCount <= 0) {
            return false;
        }
        Set<String> members = this.waiters.computeIfAbsent(barrierId, ignored -> new HashSet<>());
        members.add(taskId);
        return members.size() >= requiredCount;
    }

    public void resetBarrier(String barrierId) {
        if (barrierId != null) {
            this.waiters.remove(barrierId);
        }
    }
}
