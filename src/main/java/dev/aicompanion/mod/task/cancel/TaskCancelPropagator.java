package dev.aicompanion.mod.task.cancel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TaskCancelPropagator {
    private final Map<String, List<String>> children = new LinkedHashMap<>();

    public void registerChild(String parentTaskId, String childTaskId) {
        if (parentTaskId == null || parentTaskId.isBlank() || childTaskId == null || childTaskId.isBlank()) {
            return;
        }
        this.children.computeIfAbsent(parentTaskId, ignored -> new ArrayList<>()).add(childTaskId);
    }

    public List<String> propagateCancel(String parentTaskId) {
        return List.copyOf(this.children.getOrDefault(parentTaskId, List.of()));
    }
}
