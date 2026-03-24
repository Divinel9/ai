package dev.aicompanion.mod.task.optimization;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PlanOptimizer {
    public static final int OPTIMIZATION_MAX_ITERATIONS = 100;

    public PlanDag optimize(PlanDag dag, OptimizationGoal goal) {
        if (dag == null) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        List<PlanDag.PlanNode> nodes = new ArrayList<>(dag.nodes());
        Comparator<PlanDag.PlanNode> comparator = switch (goal == null ? OptimizationGoal.TIME : goal) {
            case RESOURCE -> Comparator.comparing(PlanDag.PlanNode::actionId);
            case RISK -> Comparator.comparing(PlanDag.PlanNode::label);
            case TIME -> Comparator.comparingInt(node -> node.actionId().length());
        };
        nodes.sort(comparator);
        return new PlanDag(nodes, dag.edges(), dag.goalType());
    }

    public enum OptimizationGoal {
        TIME,
        RESOURCE,
        RISK
    }
}
