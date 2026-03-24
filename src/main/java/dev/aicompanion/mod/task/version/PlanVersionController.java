package dev.aicompanion.mod.task.version;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlanVersionController {
    public static final int MAX_PLAN_VERSIONS = 5;
    private static final int AUTO_SAVE_INTERVAL = 300;
    private static final int MAX_RECOVERY_ATTEMPTS = 3;
    private static final boolean CORRUPTION_CHECK_ENABLED = true;
    private static final int DIFF_MAX_SIZE = 50;

    private final LinkedHashMap<Integer, PlanDag> versions = new LinkedHashMap<>();
    private final Map<String, RecoveryPoint> recoveryPoints = new LinkedHashMap<>();
    private int nextVersionId = 1;

    public int saveVersion(PlanDag dag) {
        if (dag == null) {
            return -1;
        }
        int versionId = this.nextVersionId++;
        this.versions.put(versionId, dag);
        while (this.versions.size() > MAX_PLAN_VERSIONS) {
            Integer oldest = this.versions.keySet().iterator().next();
            this.versions.remove(oldest);
        }
        return versionId;
    }

    public PlanDag loadVersion(int versionId) {
        PlanDag dag = this.versions.get(versionId);
        return dag == null ? new PlanDag(java.util.List.of(), java.util.List.of(), "generic") : dag;
    }

    public String diffSummary(int leftVersion, int rightVersion) {
        PlanDag left = loadVersion(leftVersion);
        PlanDag right = loadVersion(rightVersion);
        int nodeDiff = Math.abs(left.nodes().size() - right.nodes().size());
        int edgeDiff = Math.abs(left.edges().size() - right.edges().size());
        return "task:plan_diff:nodes=" + Math.min(DIFF_MAX_SIZE, nodeDiff) + ":edges=" + Math.min(DIFF_MAX_SIZE, edgeDiff);
    }

    public boolean shouldAutoSave(long tick) {
        return tick >= 0L && tick % AUTO_SAVE_INTERVAL == 0L;
    }

    public void saveRecoveryPoint(String key, PlanDag dag, long tick) {
        if (key == null || key.isBlank() || dag == null) {
            return;
        }
        this.recoveryPoints.put(key, new RecoveryPoint(copyOf(dag), Math.max(0L, tick), 0, false));
        while (this.recoveryPoints.size() > MAX_PLAN_VERSIONS) {
            String oldest = this.recoveryPoints.keySet().iterator().next();
            this.recoveryPoints.remove(oldest);
        }
    }

    public PlanDag recover(String key) {
        RecoveryPoint point = key == null ? null : this.recoveryPoints.get(key);
        if (point == null || point.corrupted() || point.attempts() >= MAX_RECOVERY_ATTEMPTS) {
            return new PlanDag(List.of(), List.of(), "generic");
        }
        if (CORRUPTION_CHECK_ENABLED && isCorrupted(point.dag())) {
            this.recoveryPoints.put(key, point.markCorrupted());
            return new PlanDag(List.of(), List.of(), "generic");
        }
        this.recoveryPoints.put(key, point.incrementAttempts());
        return copyOf(point.dag());
    }

    public boolean isCorrupted(PlanDag dag) {
        if (dag == null) {
            return true;
        }
        return dag.nodes().stream().anyMatch(node -> node == null || node.id().isBlank() || node.actionId().isBlank())
            || dag.edges().stream().anyMatch(edge -> edge == null || edge.fromId().isBlank() || edge.toId().isBlank());
    }

    private PlanDag copyOf(PlanDag dag) {
        return new PlanDag(dag.nodes(), dag.edges(), dag.goalType());
    }

    private record RecoveryPoint(PlanDag dag, long tick, int attempts, boolean corrupted) {
        private RecoveryPoint {
            dag = dag == null ? new PlanDag(List.of(), List.of(), "generic") : dag;
            tick = Math.max(0L, tick);
            attempts = Math.max(0, attempts);
        }

        private RecoveryPoint incrementAttempts() {
            return new RecoveryPoint(this.dag, this.tick, this.attempts + 1, this.corrupted);
        }

        private RecoveryPoint markCorrupted() {
            return new RecoveryPoint(this.dag, this.tick, this.attempts, true);
        }
    }
}
