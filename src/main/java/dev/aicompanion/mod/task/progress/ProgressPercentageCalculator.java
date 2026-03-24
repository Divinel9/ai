package dev.aicompanion.mod.task.progress;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.Set;

public final class ProgressPercentageCalculator {
    public static final float PROGRESS_WEIGHT_FACTOR = 1.0f;

    public float calculateProgress(PlanDag dag) {
        if (dag == null || dag.nodes().isEmpty()) {
            return 0.0f;
        }
        return calculateProgress(dag.nodeCount(), 0);
    }

    static float calculateProgress(int totalNodes, int completedNodes) {
        if (totalNodes <= 0) {
            return 0.0f;
        }
        float ratio = Math.max(0.0f, Math.min(1.0f, completedNodes / (float) totalNodes));
        return Math.max(0.0f, Math.min(1.0f, ratio * PROGRESS_WEIGHT_FACTOR));
    }

    public float calculateProgress(PlanDag dag, Set<String> completedNodeIds) {
        if (dag == null || dag.nodes().isEmpty()) {
            return 0.0f;
        }
        int completed = completedNodeIds == null ? 0 : (int) dag.nodes().stream().filter(node -> completedNodeIds.contains(node.id())).count();
        return calculateProgress(dag.nodeCount(), completed);
    }
}
