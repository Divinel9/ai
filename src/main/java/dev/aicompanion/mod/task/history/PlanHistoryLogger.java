package dev.aicompanion.mod.task.history;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class PlanHistoryLogger {
    public static final int PLAN_HISTORY_MAX = 100;

    private final Deque<PlanRecord> history = new ArrayDeque<>();

    public void logPlan(PlanDag dag, PlanOutcome outcome) {
        if (dag == null || outcome == null) {
            return;
        }
        this.history.addLast(new PlanRecord(dag.goalType(), dag.nodeCount(), outcome));
        while (this.history.size() > PLAN_HISTORY_MAX) {
            this.history.removeFirst();
        }
    }

    public List<PlanRecord> getHistory(int limit) {
        int safeLimit = Math.max(0, limit);
        List<PlanRecord> records = new ArrayList<>();
        int index = 0;
        for (PlanRecord record : this.history) {
            if (index++ >= safeLimit) {
                break;
            }
            records.add(record);
        }
        return List.copyOf(records);
    }

    public enum PlanOutcome {
        SUCCESS,
        FAILED,
        CANCELLED
    }

    public record PlanRecord(String planType, int nodeCount, PlanOutcome outcome) {
        public PlanRecord {
            planType = planType == null || planType.isBlank() ? "generic" : planType;
            nodeCount = Math.max(0, nodeCount);
            outcome = outcome == null ? PlanOutcome.FAILED : outcome;
        }
    }
}
