package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TaskDependencyGraph {
    private static final int MAX_GRAPH_DEPTH = 10;
    private final Map<String, Set<String>> adjacency = new HashMap<>();

    public void addDependency(String taskId, String dependsOn) {
        if (taskId == null || taskId.isBlank() || dependsOn == null || dependsOn.isBlank()) {
            return;
        }
        this.adjacency.computeIfAbsent(taskId, ignored -> new HashSet<>()).add(dependsOn);
        this.adjacency.computeIfAbsent(dependsOn, ignored -> new HashSet<>());
        if (hasCycle()) {
            this.adjacency.getOrDefault(taskId, Set.of()).remove(dependsOn);
            throw new IllegalStateException("task dependency cycle");
        }
    }

    public List<String> getExecutionOrder() {
        TaskDependencyGraph copy = snapshotCopy();
        Map<String, Integer> indegree = new HashMap<>();
        copy.adjacency.forEach((task, deps) -> indegree.put(task, deps.size()));
        ArrayDeque<String> ready = new ArrayDeque<>();
        indegree.forEach((task, degree) -> {
            if (degree == 0) {
                ready.add(task);
            }
        });
        List<String> ordered = new ArrayList<>();
        while (!ready.isEmpty()) {
            String node = ready.removeFirst();
            ordered.add(node);
            for (Map.Entry<String, Set<String>> entry : copy.adjacency.entrySet()) {
                if (!entry.getValue().remove(node)) {
                    continue;
                }
                int degree = indegree.merge(entry.getKey(), -1, Integer::sum);
                if (degree == 0) {
                    ready.add(entry.getKey());
                }
            }
        }
        if (ordered.size() != indegree.size()) {
            throw new IllegalStateException("task dependency cycle");
        }
        return List.copyOf(ordered);
    }

    public boolean hasCycle() {
        try {
            snapshotCopy().getExecutionOrder();
            return false;
        } catch (IllegalStateException exception) {
            return true;
        }
    }

    public Map<String, Set<String>> snapshot() {
        Map<String, Set<String>> copy = new HashMap<>();
        this.adjacency.forEach((task, deps) -> copy.put(task, Set.copyOf(deps)));
        return copy;
    }

    public Set<String> dependentsOf(String taskId) {
        Set<String> dependents = new HashSet<>();
        if (taskId == null || taskId.isBlank()) {
            return dependents;
        }
        for (Map.Entry<String, Set<String>> entry : this.adjacency.entrySet()) {
            if (entry.getValue().contains(taskId)) {
                dependents.add(entry.getKey());
            }
        }
        return Set.copyOf(dependents);
    }

    public int maxDepth() {
        int depth = 0;
        for (String taskId : this.adjacency.keySet()) {
            depth = Math.max(depth, depthOf(taskId, new HashSet<>(), 0));
        }
        return Math.min(MAX_GRAPH_DEPTH, depth);
    }

    private int depthOf(String taskId, Set<String> seen, int currentDepth) {
        if (!seen.add(taskId) || currentDepth >= MAX_GRAPH_DEPTH) {
            return currentDepth;
        }
        int depth = currentDepth;
        for (String dependency : this.adjacency.getOrDefault(taskId, Set.of())) {
            depth = Math.max(depth, depthOf(dependency, seen, currentDepth + 1));
        }
        seen.remove(taskId);
        return depth;
    }

    private TaskDependencyGraph snapshotCopy() {
        TaskDependencyGraph graph = new TaskDependencyGraph();
        this.adjacency.forEach((task, deps) -> graph.adjacency.put(task, new HashSet<>(deps)));
        return graph;
    }
}
