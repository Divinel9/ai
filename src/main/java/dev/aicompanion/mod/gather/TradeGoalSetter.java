package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Optional;

final class TradeGoalSetter {
    static final int MAX_GOALS = 5;
    static final long GOAL_UPDATE_INTERVAL = 600L;
    static final double GOAL_PRIORITY_DECAY = 0.01D;
    static final int GOAL_PRIORITY_HIGH = 1;

    record TradeGoal(String goalType, String target, int targetAmount, int current) {}
    record EconomicGoal(String goalType, int targetAmount, long deadline, int priority) {}

    private TradeGoal currentGoal;
    private final java.util.List<TradeGoal> goals = new java.util.ArrayList<>();

    void setGoal(TradeGoal goal) {
        this.currentGoal = goal == null ? null : new TradeGoal(
            normalize(goal.goalType(), "goal"),
            normalize(goal.target(), "target"),
            Math.max(0, goal.targetAmount()),
            Math.max(0, goal.current())
        );
        if (this.currentGoal != null) {
            if (this.goals.size() >= MAX_GOALS) {
                this.goals.remove(0);
            }
            this.goals.add(this.currentGoal);
        }
    }

    Optional<TradeGoal> currentGoal() {
        return Optional.ofNullable(this.currentGoal);
    }

    boolean updateProgress(String target, int amount) {
        if (this.currentGoal == null || amount <= 0) {
            return false;
        }
        String normalizedTarget = normalize(target, "");
        if (!this.currentGoal.target().equals(normalizedTarget)) {
            return false;
        }
        int updated = Math.min(this.currentGoal.targetAmount(), this.currentGoal.current() + amount);
        this.currentGoal = new TradeGoal(this.currentGoal.goalType(), this.currentGoal.target(), this.currentGoal.targetAmount(), updated);
        return updated >= this.currentGoal.targetAmount();
    }

    String emitCode(TradeGoal goal) {
        TradeGoal normalized = goal == null ? new TradeGoal("goal", "target", 0, 0) : goal;
        return "trade:goal:type=" + normalized.goalType()
            + ":target=" + normalized.target()
            + ":progress=" + normalized.current()
            + "/" + normalized.targetAmount();
    }

    EconomicGoal setEconomicGoal(String goalType, int targetAmount, long deadline) {
        return new EconomicGoal(
            normalize(goalType, "goal"),
            Math.max(0, targetAmount),
            Math.max(0L, deadline),
            GOAL_PRIORITY_HIGH
        );
    }

    String emitEconomicCode(EconomicGoal goal) {
        EconomicGoal safeGoal = goal == null ? new EconomicGoal("goal", 0, 0L, GOAL_PRIORITY_HIGH) : goal;
        return "trade:economic_goal:type=" + safeGoal.goalType()
            + ":target=" + safeGoal.targetAmount()
            + ":deadline=" + safeGoal.deadline()
            + ":priority=" + safeGoal.priority();
    }

    private static String normalize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.toLowerCase(Locale.ROOT);
    }
}
