package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import java.util.Map;

public final class PriorityInversionPreventer {
    public static final int INVERSION_CHECK_INTERVAL = 100;

    public void checkAndPrevent(Map<String, TaskPriority> taskPriorities, Map<String, List<String>> lockOwners) {
        if (taskPriorities == null || lockOwners == null) {
            return;
        }
        for (List<String> owners : lockOwners.values()) {
            if (owners == null || owners.isEmpty()) {
                continue;
            }
            TaskPriority inherited = owners.stream()
                .map(taskPriorities::get)
                .filter(priority -> priority != null)
                .min(java.util.Comparator.comparingInt(TaskPriority::level))
                .orElse(null);
            if (inherited == null) {
                continue;
            }
            for (String owner : owners) {
                TaskPriority current = taskPriorities.get(owner);
                if (current != null && inherited.isHigherThan(current)) {
                    taskPriorities.put(owner, inherited);
                }
            }
        }
    }
}
