package dev.aicompanion.mod.task.optimization;

import dev.aicompanion.mod.task.analysis.PlanComplexityScorer;
import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.ArrayList;
import java.util.List;

public final class PlanSimplifier {
    public static final int SIMPLIFY_MIN_TASKS = 2;

    public PlanDag simplify(PlanDag dag, int targetComplexity) {
        if (dag == null) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        PlanComplexityScorer scorer = new PlanComplexityScorer();
        if (scorer.scoreComplexity(dag) <= targetComplexity || dag.nodeCount() <= SIMPLIFY_MIN_TASKS) {
            return dag;
        }
        List<PlanDag.PlanNode> reducedNodes = new ArrayList<>(dag.nodes().subList(0, Math.max(SIMPLIFY_MIN_TASKS, dag.nodeCount() / 2)));
        List<PlanDag.PlanEdge> reducedEdges = dag.edges().stream()
            .filter(edge -> reducedNodes.stream().anyMatch(node -> node.id().equals(edge.fromId()))
                && reducedNodes.stream().anyMatch(node -> node.id().equals(edge.toId())))
            .toList();
        return new PlanDag(reducedNodes, reducedEdges, dag.goalType());
    }
}
