package dev.aicompanion.mod.task.distributed;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TaskDistributor {
    public static final int MAX_TASKS_PER_COMPANION = 5;

    public Map<Integer, List<String>> distribute(List<String> tasks, int companionCount) {
        if (companionCount <= 0) {
            return Map.of();
        }
        Map<Integer, List<String>> assignments = new LinkedHashMap<>();
        for (int index = 0; index < companionCount; index++) {
            assignments.put(index, new ArrayList<>());
        }
        if (tasks == null || tasks.isEmpty()) {
            return immutable(assignments);
        }
        int cursor = 0;
        for (String task : tasks) {
            if (task == null || task.isBlank()) {
                continue;
            }
            int checked = 0;
            while (checked < companionCount && isOverloaded(assignments.get(cursor).size())) {
                cursor = (cursor + 1) % companionCount;
                checked++;
            }
            if (checked >= companionCount && isOverloaded(assignments.get(cursor).size())) {
                break;
            }
            assignments.get(cursor).add(task);
            cursor = (cursor + 1) % companionCount;
        }
        return immutable(assignments);
    }

    public boolean isOverloaded(int assignedCount) {
        return assignedCount >= MAX_TASKS_PER_COMPANION;
    }

    public Map<String, List<CompanionTask>> distribute(List<CompanionTask> tasks) {
        Map<String, List<CompanionTask>> assignments = new LinkedHashMap<>();
        if (tasks == null || tasks.isEmpty()) {
            return assignments;
        }
        int workerCount = Math.min(tasks.size(), MAX_TASKS_PER_COMPANION);
        for (int i = 0; i < workerCount; i++) {
            assignments.put("companion-" + i, new ArrayList<>());
        }
        int worker = 0;
        for (CompanionTask task : tasks) {
            if (task == null) {
                continue;
            }
            String workerId = "companion-" + worker;
            assignments.get(workerId).add(task);
            worker = (worker + 1) % workerCount;
        }
        return assignments.entrySet().stream()
            .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), List.copyOf(entry.getValue())), LinkedHashMap::putAll);
    }

    private Map<Integer, List<String>> immutable(Map<Integer, List<String>> assignments) {
        return assignments.entrySet().stream()
            .collect(LinkedHashMap::new, (map, entry) -> map.put(entry.getKey(), List.copyOf(entry.getValue())), LinkedHashMap::putAll);
    }
}
