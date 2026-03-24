package dev.aicompanion.mod.task.dependency;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;

public final class TaskDependencyResolver {
    public List<CompanionTask> getExecutable(TaskDependencyGraph graph, List<CompanionTask> tasks) {
        if (graph == null || tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        List<String> ready = graph.getReady();
        List<CompanionTask> executable = new ArrayList<>();
        for (CompanionTask task : tasks) {
            if (task != null && ready.contains(task.id())) {
                executable.add(task);
            }
        }
        return List.copyOf(executable);
    }
}
