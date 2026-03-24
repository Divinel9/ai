package dev.aicompanion.mod.task.dependency;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskDependencyGraph;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class DependencyResolverV2 {
    public static final int MAX_DEPENDENCY_DEPTH = 10;

    public List<CompanionTask> resolveOrder(List<CompanionTask> tasks, TaskDependencyGraph graph) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        if (graph == null) {
            return List.copyOf(tasks);
        }
        Map<String, CompanionTask> byId = tasks.stream().collect(java.util.stream.Collectors.toMap(CompanionTask::id, task -> task, (left, right) -> left));
        List<CompanionTask> ordered = new ArrayList<>();
        for (String id : graph.getExecutionOrder()) {
            CompanionTask task = byId.get(id);
            if (task != null && ordered.size() < MAX_DEPENDENCY_DEPTH * 10) {
                ordered.add(task);
            }
        }
        for (CompanionTask task : tasks) {
            if (!ordered.contains(task)) {
                ordered.add(task);
            }
        }
        return List.copyOf(ordered);
    }
}
