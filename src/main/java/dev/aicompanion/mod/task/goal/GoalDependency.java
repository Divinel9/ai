package dev.aicompanion.mod.task.goal;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class GoalDependency {
    private final Map<String, Set<String>> dependencies = new HashMap<>();
    private final Set<String> completedGoals = new HashSet<>();

    public void addDependency(String goalId, String dependsOnGoalId) {
        if (goalId == null || goalId.isBlank() || dependsOnGoalId == null || dependsOnGoalId.isBlank()) {
            return;
        }
        this.dependencies.computeIfAbsent(goalId, ignored -> new HashSet<>()).add(dependsOnGoalId);
        if (hasCycle(goalId)) {
            this.dependencies.getOrDefault(goalId, Collections.emptySet()).remove(dependsOnGoalId);
            throw new IllegalStateException("goal dependency cycle");
        }
    }

    public void markCompleted(String goalId) {
        if (goalId != null && !goalId.isBlank()) {
            this.completedGoals.add(goalId);
        }
    }

    public boolean canStart(String goalId) {
        if (goalId == null || goalId.isBlank()) {
            return true;
        }
        return this.dependencies.getOrDefault(goalId, Set.of()).stream().allMatch(this.completedGoals::contains);
    }

    public boolean hasCycle(String goalId) {
        return visit(goalId, new HashSet<>(), new HashSet<>());
    }

    private boolean visit(String goalId, Set<String> visiting, Set<String> visited) {
        if (!visiting.add(goalId)) {
            return true;
        }
        if (!visited.add(goalId)) {
            visiting.remove(goalId);
            return false;
        }
        for (String dependency : this.dependencies.getOrDefault(goalId, Set.of())) {
            if (visit(dependency, visiting, visited)) {
                return true;
            }
        }
        visiting.remove(goalId);
        return false;
    }

    public Map<String, Set<String>> snapshot() {
        Map<String, Set<String>> copy = new HashMap<>();
        this.dependencies.forEach((key, value) -> copy.put(key, Set.copyOf(value)));
        return copy;
    }
}
