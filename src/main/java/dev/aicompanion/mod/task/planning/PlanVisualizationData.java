package dev.aicompanion.mod.task.planning;

import java.util.StringJoiner;

public final class PlanVisualizationData {
    public static final int MAX_VISUALIZATION_NODES = 20;

    public String toStatusCode(PlanDag dag) {
        if (dag == null || dag.nodes().isEmpty()) {
            return "task:plan_dag:nodes=0:edges=0:goal=generic";
        }
        StringJoiner nodeJoiner = new StringJoiner(",");
        int limit = Math.min(MAX_VISUALIZATION_NODES, dag.nodes().size());
        for (int index = 0; index < limit; index++) {
            nodeJoiner.add(dag.nodes().get(index).actionId());
        }
        return "task:plan_dag:nodes=" + dag.nodes().size()
            + ":edges=" + dag.edges().size()
            + ":goal=" + dag.goalType()
            + ":preview=" + nodeJoiner;
    }
}
