package dev.aicompanion.mod.task.visualization;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record TaskQueueSnapshot(int queueSize, Map<TaskPriority, Integer> priorityCounts) {
    public static TaskQueueSnapshot snapshot(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return new TaskQueueSnapshot(0, Map.of());
        }
        Map<TaskPriority, Integer> counts = new EnumMap<>(TaskPriority.class);
        for (CompanionTask task : tasks) {
            if (task == null) {
                continue;
            }
            counts.merge(task.priority(), 1, Integer::sum);
        }
        return new TaskQueueSnapshot(tasks.size(), Map.copyOf(counts));
    }
}
