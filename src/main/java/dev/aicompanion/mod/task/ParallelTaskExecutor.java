package dev.aicompanion.mod.task;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ParallelTaskExecutor {
    static final int MAX_PARALLEL = 2;

    public List<Set<String>> getParallelBatches(TaskDependencyGraph graph) {
        if (graph == null) {
            return List.of();
        }
        Map<String, Set<String>> adjacency = graph.snapshot();
        Set<String> completed = new LinkedHashSet<>();
        List<Set<String>> batches = new ArrayList<>();
        while (completed.size() < adjacency.size()) {
            Set<String> ready = getReadyTasks(graph, completed);
            if (ready.isEmpty()) {
                break;
            }
            Set<String> batch = new LinkedHashSet<>();
            for (String task : ready) {
                batch.add(task);
                if (batch.size() >= MAX_PARALLEL) {
                    break;
                }
            }
            completed.addAll(batch);
            batches.add(Set.copyOf(batch));
        }
        return List.copyOf(batches);
    }

    public Set<String> getReadyTasks(TaskDependencyGraph graph, Set<String> completed) {
        if (graph == null) {
            return Set.of();
        }
        Set<String> finished = completed == null ? Set.of() : completed;
        Set<String> ready = new LinkedHashSet<>();
        graph.snapshot().forEach((task, deps) -> {
            if (!finished.contains(task) && finished.containsAll(deps)) {
                ready.add(task);
            }
        });
        return Set.copyOf(ready);
    }
}
