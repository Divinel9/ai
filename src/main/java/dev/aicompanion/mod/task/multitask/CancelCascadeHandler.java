package dev.aicompanion.mod.task.multitask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CancelCascadeHandler {
    public static final int CASCADE_MAX_DEPTH = 10;

    public List<String> cascadeCancel(String cancelledTaskId, Map<String, List<String>> dependencyMap) {
        if (cancelledTaskId == null || cancelledTaskId.isBlank() || dependencyMap == null || dependencyMap.isEmpty()) {
            return List.of();
        }
        ArrayDeque<String> queue = new ArrayDeque<>();
        queue.add(cancelledTaskId);
        Set<String> cancelled = new HashSet<>();
        while (!queue.isEmpty() && cancelled.size() < CASCADE_MAX_DEPTH) {
            String current = queue.removeFirst();
            for (Map.Entry<String, List<String>> entry : dependencyMap.entrySet()) {
                if (entry.getValue().contains(current) && cancelled.add(entry.getKey())) {
                    queue.addLast(entry.getKey());
                }
            }
        }
        return new ArrayList<>(cancelled);
    }
}
