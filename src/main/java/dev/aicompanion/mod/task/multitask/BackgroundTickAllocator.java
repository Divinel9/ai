package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BackgroundTickAllocator {
    public static final int BACKGROUND_MAX_TICKS = 5;

    public Map<String, Integer> allocateTicks(List<CompanionTask> backgroundTasks, int availableTicks) {
        if (backgroundTasks == null || backgroundTasks.isEmpty()) {
            return Map.of();
        }
        int safeTicks = Math.max(0, availableTicks);
        int count = (int) backgroundTasks.stream().filter(task -> task != null).count();
        if (count == 0) {
            return Map.of();
        }
        int perTask = Math.min(BACKGROUND_MAX_TICKS, Math.max(1, safeTicks / count));
        Map<String, Integer> allocation = new LinkedHashMap<>();
        for (CompanionTask task : backgroundTasks) {
            if (task != null) {
                allocation.put(task.id(), perTask);
            }
        }
        return Map.copyOf(allocation);
    }
}
