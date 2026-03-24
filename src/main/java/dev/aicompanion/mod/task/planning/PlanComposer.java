package dev.aicompanion.mod.task.planning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlanComposer {
    public static final int COMPOSE_MAX_SUBPLANS = 10;

    public PlanDag compose(List<PlanDag> subPlans, List<TaskDependency> interDependencies) {
        if (subPlans == null || subPlans.isEmpty()) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        Map<String, PlanDag.PlanNode> nodes = new LinkedHashMap<>();
        List<PlanDag.PlanEdge> edges = new ArrayList<>();
        String goalType = "composed";
        int count = 0;
        for (PlanDag subPlan : subPlans) {
            if (subPlan == null || count++ >= COMPOSE_MAX_SUBPLANS) {
                continue;
            }
            goalType = subPlan.goalType();
            for (PlanDag.PlanNode node : subPlan.nodes()) {
                nodes.putIfAbsent(node.id(), node);
            }
            for (PlanDag.PlanEdge edge : subPlan.edges()) {
                if (!edges.contains(edge)) {
                    edges.add(edge);
                }
            }
        }
        if (interDependencies != null) {
            for (TaskDependency dependency : interDependencies) {
                if (dependency == null) {
                    continue;
                }
                PlanDag.PlanEdge edge = new PlanDag.PlanEdge(dependency.prerequisiteTaskId(), dependency.dependentTaskId());
                if (!edges.contains(edge)) {
                    edges.add(edge);
                }
            }
        }
        return new PlanDag(List.copyOf(nodes.values()), List.copyOf(edges), goalType);
    }

    public record TaskDependency(String prerequisiteTaskId, String dependentTaskId) {
        public TaskDependency {
            prerequisiteTaskId = prerequisiteTaskId == null ? "" : prerequisiteTaskId;
            dependentTaskId = dependentTaskId == null ? "" : dependentTaskId;
        }
    }
}
