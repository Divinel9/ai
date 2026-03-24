package dev.aicompanion.mod.task.goal;

import java.util.ArrayDeque;
import java.util.List;

public final class GoalHistory {
    static final int MAX_HISTORY = 50;
    private final ArrayDeque<GoalRecord> history = new ArrayDeque<>();

    public record GoalRecord(LongTermGoal goal, String outcome, long endTick) {}

    public void addToHistory(LongTermGoal goal, String outcome, long endTick) {
        if (goal == null) {
            return;
        }
        this.history.addLast(new GoalRecord(goal, outcome == null ? "" : outcome, Math.max(0L, endTick)));
        while (this.history.size() > MAX_HISTORY) {
            this.history.removeFirst();
        }
    }

    public List<GoalRecord> getHistory() {
        return List.copyOf(this.history);
    }

    public double getCompletionRate() {
        if (this.history.isEmpty()) {
            return 0.0D;
        }
        long completed = this.history.stream().filter(record -> "complete".equals(record.outcome())).count();
        return (double) completed / this.history.size();
    }
}
