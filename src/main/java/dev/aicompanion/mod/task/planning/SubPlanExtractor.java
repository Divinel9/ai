package dev.aicompanion.mod.task.planning;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SubPlanExtractor {
    public static final int SUBPLAN_MAX_DEPTH = 5;

    public PlanDag extractSubPlan(PlanDag fullPlan, String taskId) {
        if (fullPlan == null || taskId == null || taskId.isBlank()) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        Set<String> includedIds = collectConnectedIds(fullPlan, taskId);
        List<PlanDag.PlanNode> nodes = fullPlan.nodes().stream()
            .filter(node -> includedIds.contains(node.id()))
            .toList();
        List<PlanDag.PlanEdge> edges = fullPlan.edges().stream()
            .filter(edge -> includedIds.contains(edge.fromId()) && includedIds.contains(edge.toId()))
            .toList();
        return new PlanDag(nodes, edges, fullPlan.goalType());
    }

    private static Set<String> collectConnectedIds(PlanDag dag, String rootTaskId) {
        Set<String> visited = new LinkedHashSet<>();
        ArrayDeque<NodeDepth> queue = new ArrayDeque<>();
        queue.addLast(new NodeDepth(rootTaskId, 0));
        while (!queue.isEmpty()) {
            NodeDepth current = queue.removeFirst();
            if (current.depth() > SUBPLAN_MAX_DEPTH || !visited.add(current.id())) {
                continue;
            }
            for (PlanDag.PlanEdge edge : dag.edges()) {
                if (edge.fromId().equals(current.id())) {
                    queue.addLast(new NodeDepth(edge.toId(), current.depth() + 1));
                }
                if (edge.toId().equals(current.id())) {
                    queue.addLast(new NodeDepth(edge.fromId(), current.depth() + 1));
                }
            }
        }
        return visited;
    }

    private record NodeDepth(String id, int depth) {}
}
