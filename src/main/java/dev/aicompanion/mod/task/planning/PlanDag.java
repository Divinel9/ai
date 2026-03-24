package dev.aicompanion.mod.task.planning;

import java.util.ArrayList;
import java.util.List;

public record PlanDag(List<PlanNode> nodes, List<PlanEdge> edges, String goalType) {
    public PlanDag {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        edges = edges == null ? List.of() : List.copyOf(edges);
        goalType = goalType == null || goalType.isBlank() ? "generic" : goalType;
    }

    public int nodeCount() {
        return this.nodes.size();
    }

    public List<PlanNode> successors(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) {
            return List.of();
        }
        List<PlanNode> successors = new ArrayList<>();
        for (PlanEdge edge : this.edges) {
            if (edge.fromId().equals(nodeId)) {
                this.nodes.stream()
                    .filter(node -> node.id().equals(edge.toId()))
                    .findFirst()
                    .ifPresent(successors::add);
            }
        }
        return List.copyOf(successors);
    }

    public record PlanNode(String id, String actionId, String label) {
        public PlanNode {
            id = id == null || id.isBlank() ? "node" : id;
            actionId = actionId == null || actionId.isBlank() ? "CHAT" : actionId;
            label = label == null || label.isBlank() ? actionId : label;
        }
    }

    public record PlanEdge(String fromId, String toId) {
        public PlanEdge {
            fromId = fromId == null || fromId.isBlank() ? "node" : fromId;
            toId = toId == null || toId.isBlank() ? "node" : toId;
        }
    }
}
