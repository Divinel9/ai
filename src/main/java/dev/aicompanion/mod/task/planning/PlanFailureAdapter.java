package dev.aicompanion.mod.task.planning;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.FailureReason;
import java.util.ArrayList;
import java.util.List;

public final class PlanFailureAdapter {
    public static final int MAX_ADAPTATION_ATTEMPTS = 3;
    private static final String RETRY_SUFFIX = "_retry";
    private static final String REROUTE_ACTION = "REPATH";
    private static final String RESTOCK_ACTION = "GATHER_RESOURCE";

    public PlanDag adaptOnFailure(PlanDag original, CompanionTask failedTask, FailureReason reason) {
        if (original == null || failedTask == null) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        List<PlanDag.PlanNode> nodes = new ArrayList<>(original.nodes());
        List<PlanDag.PlanEdge> edges = new ArrayList<>(original.edges());
        String fallbackAction = fallbackAction(reason);
        PlanDag.PlanNode fallback = new PlanDag.PlanNode(
            failedTask.id() + RETRY_SUFFIX,
            fallbackAction,
            fallbackAction.toLowerCase());
        nodes.add(fallback);
        edges.add(new PlanDag.PlanEdge(failedTask.id(), fallback.id()));
        return new PlanDag(nodes, edges, original.goalType());
    }

    private static String fallbackAction(FailureReason reason) {
        if (reason == FailureReason.RESOURCE_MISSING || reason == FailureReason.INVENTORY_FULL) {
            return RESTOCK_ACTION;
        }
        if (reason == FailureReason.BLOCKED || reason == FailureReason.PATH_BLOCKED) {
            return REROUTE_ACTION;
        }
        return "RETRY_TASK";
    }
}
