package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.Comparator;
import java.util.List;

public final class InterleavingPriorityEngine {
    public static final int INTERLEAVE_QUANTUM_TICKS = 40;

    public CompanionTask selectNext(List<CompanionTask> activeTasks, long currentTick) {
        if (activeTasks == null || activeTasks.isEmpty()) {
            return null;
        }
        return activeTasks.stream()
            .filter(task -> task != null)
            .min(Comparator
                .comparingInt((CompanionTask task) -> task.priority().level())
                .thenComparingLong(task -> Math.floorMod(currentTick - task.updatedAt(), INTERLEAVE_QUANTUM_TICKS)))
            .orElse(null);
    }
}
