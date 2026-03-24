package dev.aicompanion.mod.task.planning;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PlanPauseResumeController {
    public static final long MAX_PAUSE_DURATION_TICKS = 24000L;
    private static final int STATE_SNAPSHOT_SIZE = 10;

    private final Set<Integer> pausedPlans = new HashSet<>();
    private final Map<Integer, PauseState> snapshots = new HashMap<>();

    public void pause(PlanDag dag) {
        if (dag == null) {
            return;
        }
        int key = System.identityHashCode(dag);
        this.pausedPlans.add(key);
        this.snapshots.put(key, new PauseState(System.currentTimeMillis(), dag.nodes().stream()
            .limit(STATE_SNAPSHOT_SIZE)
            .map(PlanDag.PlanNode::id)
            .toList()));
    }

    public void resume(PlanDag dag) {
        if (dag == null) {
            return;
        }
        int key = System.identityHashCode(dag);
        this.pausedPlans.remove(key);
        this.snapshots.remove(key);
    }

    public boolean isPaused(PlanDag dag) {
        return dag != null && this.pausedPlans.contains(System.identityHashCode(dag));
    }

    public boolean shouldExpirePause(PlanDag dag, long pausedTicks) {
        if (dag == null) {
            return false;
        }
        return pausedTicks > MAX_PAUSE_DURATION_TICKS;
    }

    public String snapshotCode(PlanDag dag) {
        if (dag == null) {
            return "task:plan_pause:none";
        }
        PauseState state = this.snapshots.get(System.identityHashCode(dag));
        if (state == null) {
            return "task:plan_pause:none";
        }
        return "task:plan_pause:snapshot_nodes=" + state.nodeIds().size();
    }

    private record PauseState(long pausedAtMillis, java.util.List<String> nodeIds) {
        private PauseState {
            pausedAtMillis = Math.max(0L, pausedAtMillis);
            nodeIds = java.util.List.copyOf(nodeIds == null ? java.util.List.of() : nodeIds);
        }
    }
}
