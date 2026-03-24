package dev.aicompanion.mod.task.dependency;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TaskDependencyGraph {
    private final Map<String, Set<String>> dependencies = new LinkedHashMap<>();
    private final Set<String> completed = new LinkedHashSet<>();

    public boolean addDependency(String prerequisite, String task) {
        if (prerequisite == null || prerequisite.isBlank() || task == null || task.isBlank()) {
            return false;
        }
        if (prerequisite.equals(task)) {
            return false;
        }
        this.dependencies.computeIfAbsent(task, ignored -> new LinkedHashSet<>()).add(prerequisite);
        this.dependencies.computeIfAbsent(prerequisite, ignored -> new LinkedHashSet<>());
        if (hasCycle()) {
            this.dependencies.getOrDefault(task, new LinkedHashSet<>()).remove(prerequisite);
            return false;
        }
        return true;
    }

    public void markComplete(String task) {
        if (task != null && !task.isBlank()) {
            this.completed.add(task);
            this.dependencies.computeIfAbsent(task, ignored -> new LinkedHashSet<>());
        }
    }

    public List<String> getReady() {
        List<String> ready = new ArrayList<>();
        this.dependencies.forEach((task, prereqs) -> {
            if (!this.completed.contains(task) && this.completed.containsAll(prereqs)) {
                ready.add(task);
            }
        });
        return List.copyOf(ready);
    }

    public boolean isBlocked(String task) {
        if (task == null || task.isBlank()) {
            return false;
        }
        return this.dependencies.getOrDefault(task, Set.of()).stream().anyMatch(prereq -> !this.completed.contains(prereq));
    }

    public List<String> topologicalOrder() {
        List<String> ordered = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String task : this.dependencies.keySet()) {
            visit(task, visited, ordered);
        }
        return List.copyOf(ordered);
    }

    private boolean hasCycle() {
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String task : this.dependencies.keySet()) {
            if (detectCycle(task, visiting, visited)) {
                return true;
            }
        }
        return false;
    }

    private boolean detectCycle(String task, Set<String> visiting, Set<String> visited) {
        if (visited.contains(task)) {
            return false;
        }
        if (!visiting.add(task)) {
            return true;
        }
        for (String dependency : this.dependencies.getOrDefault(task, Set.of())) {
            if (detectCycle(dependency, visiting, visited)) {
                return true;
            }
        }
        visiting.remove(task);
        visited.add(task);
        return false;
    }

    private void visit(String task, Set<String> visited, List<String> ordered) {
        if (!visited.add(task)) {
            return;
        }
        for (String dependency : this.dependencies.getOrDefault(task, Set.of())) {
            visit(dependency, visited, ordered);
        }
        if (!ordered.contains(task)) {
            ordered.add(task);
        }
    }
}
