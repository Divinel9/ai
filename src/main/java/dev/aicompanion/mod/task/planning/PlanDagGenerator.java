package dev.aicompanion.mod.task.planning;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PlanDagGenerator {
    public static final int MAX_DAG_NODES = 50;
    private static final String BUILD = "build";
    private static final String GATHER = "gather";
    private static final String DIG = "dig";

    public PlanDag generateDag(String goalDescription, List<CompanionTask> availableTasks) {
        String goalType = goalType(goalDescription);
        List<PlanDag.PlanNode> nodes = new ArrayList<>();
        List<PlanDag.PlanEdge> edges = new ArrayList<>();
        if (availableTasks == null || availableTasks.isEmpty()) {
            return new PlanDag(List.of(), List.of(), goalType);
        }
        String previousNodeId = "";
        for (CompanionTask task : availableTasks) {
            if (task == null || nodes.size() >= MAX_DAG_NODES || !matchesGoal(goalType, task)) {
                continue;
            }
            PlanDag.PlanNode node = new PlanDag.PlanNode(task.id(), task.actionId(), task.goal());
            nodes.add(node);
            if (!previousNodeId.isBlank()) {
                edges.add(new PlanDag.PlanEdge(previousNodeId, node.id()));
            }
            previousNodeId = node.id();
        }
        return new PlanDag(nodes, edges, goalType);
    }

    static String goalType(String goalDescription) {
        String normalized = goalDescription == null ? "" : goalDescription.toLowerCase(Locale.ROOT);
        if (normalized.contains(BUILD) || normalized.contains("house")) {
            return BUILD;
        }
        if (normalized.contains(GATHER) || normalized.contains("collect")) {
            return GATHER;
        }
        if (normalized.contains(DIG) || normalized.contains("mine")) {
            return DIG;
        }
        return "generic";
    }

    private static boolean matchesGoal(String goalType, CompanionTask task) {
        if (goalType.equals("generic")) {
            return true;
        }
        String normalizedAction = task.actionId().toLowerCase(Locale.ROOT);
        String normalizedGoal = task.goal().toLowerCase(Locale.ROOT);
        return normalizedAction.contains(goalType) || normalizedGoal.contains(goalType);
    }
}
