package dev.aicompanion.mod.task.planning;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashSet;
import java.util.Set;

public final class PlanTransitionHandler {
    public static final int TRANSITION_GRACE_TICKS = 40;

    public TransitionResult transition(PlanDag from, PlanDag to, CompanionEntity companion) {
        if (from == null || to == null) {
            return new TransitionResult(0, 0, TRANSITION_GRACE_TICKS, false, companion != null);
        }
        Set<String> fromIds = new LinkedHashSet<>(from.nodes().stream().map(PlanDag.PlanNode::id).toList());
        Set<String> toIds = new LinkedHashSet<>(to.nodes().stream().map(PlanDag.PlanNode::id).toList());
        int shared = (int) fromIds.stream().filter(toIds::contains).count();
        int replaced = Math.max(0, toIds.size() - shared);
        boolean smooth = shared > 0 || from.goalType().equals(to.goalType());
        return new TransitionResult(shared, replaced, TRANSITION_GRACE_TICKS, smooth, companion != null);
    }

    public record TransitionResult(int sharedNodes, int replacedNodes, int graceTicks, boolean smooth, boolean companionAware) {
        public TransitionResult {
            sharedNodes = Math.max(0, sharedNodes);
            replacedNodes = Math.max(0, replacedNodes);
            graceTicks = Math.max(0, graceTicks);
        }
    }
}
