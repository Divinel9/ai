package dev.aicompanion.mod.task.analysis;

import dev.aicompanion.mod.task.TaskDependencyGraph;
import dev.aicompanion.mod.task.planning.PlanDag;

public final class PlanComplexityScorer {
    public static final int COMPLEXITY_HIGH_THRESHOLD = 70;
    private static final double STEP_WEIGHT = 0.3D;
    private static final double DEPENDENCY_WEIGHT = 0.3D;
    private static final double RESOURCE_WEIGHT = 0.2D;
    private static final double TIME_WEIGHT = 0.2D;

    public int scoreComplexity(PlanDag dag) {
        if (dag == null) {
            return 0;
        }
        int nodeScore = Math.min(50, dag.nodeCount() * 5);
        int edgeScore = Math.min(30, dag.edges().size() * 4);
        int varietyScore = (int) dag.nodes().stream().map(PlanDag.PlanNode::actionId).distinct().count() * 5;
        return Math.max(0, Math.min(100, nodeScore + edgeScore + varietyScore));
    }

    public double scoreComplexity(PlanDag dag, TaskDependencyGraph graph, int resourceKinds, long estimatedTicks) {
        double stepScore = dag == null ? 0.0D : Math.min(1.0D, dag.nodeCount() / 20.0D);
        double dependencyScore = graph == null ? 0.0D : Math.min(1.0D, graph.maxDepth() / 10.0D);
        double resourceScore = Math.min(1.0D, Math.max(0, resourceKinds) / 10.0D);
        double timeScore = Math.min(1.0D, Math.max(0L, estimatedTicks) / 6000.0D);
        return Math.max(0.0D, Math.min(1.0D,
            (stepScore * STEP_WEIGHT)
                + (dependencyScore * DEPENDENCY_WEIGHT)
                + (resourceScore * RESOURCE_WEIGHT)
                + (timeScore * TIME_WEIGHT)));
    }
}
