package dev.aicompanion.mod.task.multitask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class DeadlockDetector {
    public static final int DEADLOCK_CHECK_INTERVAL = 200;

    public Optional<List<String>> detectDeadlock(Map<String, List<String>> taskWaitGraph) {
        if (taskWaitGraph == null || taskWaitGraph.isEmpty()) {
            return Optional.empty();
        }
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        List<String> path = new ArrayList<>();
        for (String node : taskWaitGraph.keySet()) {
            if (dfs(node, taskWaitGraph, visited, visiting, path)) {
                return Optional.of(List.copyOf(path));
            }
        }
        return Optional.empty();
    }

    private static boolean dfs(
        String node,
        Map<String, List<String>> graph,
        Set<String> visited,
        Set<String> visiting,
        List<String> path
    ) {
        if (visiting.contains(node)) {
            path.add(node);
            return true;
        }
        if (!visited.add(node)) {
            return false;
        }
        visiting.add(node);
        for (String next : graph.getOrDefault(node, List.of())) {
            if (dfs(next, graph, visited, visiting, path)) {
                if (!path.contains(node)) {
                    path.add(0, node);
                }
                return true;
            }
        }
        visiting.remove(node);
        return false;
    }
}
