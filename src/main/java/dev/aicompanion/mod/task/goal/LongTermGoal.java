package dev.aicompanion.mod.task.goal;

public record LongTermGoal(
    String goalId,
    String description,
    String targetMetric,
    int targetValue,
    int currentValue,
    long createdTick,
    GoalPriority priority
) {
    public LongTermGoal(String goalId, String description, String targetMetric, int targetValue, int currentValue, long createdTick) {
        this(goalId, description, targetMetric, targetValue, currentValue, createdTick, GoalPriority.RESOURCE);
    }

    public LongTermGoal {
        goalId = goalId == null ? "" : goalId;
        description = description == null ? "" : description;
        targetMetric = targetMetric == null ? "" : targetMetric;
        targetValue = Math.max(0, targetValue);
        currentValue = Math.max(0, currentValue);
        createdTick = Math.max(0L, createdTick);
        priority = priority == null ? GoalPriority.RESOURCE : priority;
    }

    public double progress() {
        if (this.targetValue <= 0) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, (double) this.currentValue / this.targetValue));
    }

    public boolean isComplete() {
        return this.currentValue >= this.targetValue && this.targetValue > 0;
    }

    public LongTermGoal withCurrentValue(int newValue) {
        return new LongTermGoal(this.goalId, this.description, this.targetMetric, this.targetValue, newValue, this.createdTick, this.priority);
    }

    public LongTermGoal withTargetValue(int newTarget) {
        return new LongTermGoal(this.goalId, this.description, this.targetMetric, newTarget, this.currentValue, this.createdTick, this.priority);
    }
}
