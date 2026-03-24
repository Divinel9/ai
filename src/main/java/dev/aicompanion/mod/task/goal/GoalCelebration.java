package dev.aicompanion.mod.task.goal;

public final class GoalCelebration {
    static final int CELEBRATION_JUMPS = 3;
    static final int CELEBRATION_COOLDOWN = 200;
    private long lastCelebrationTick = -(CELEBRATION_COOLDOWN + 1);

    public String triggerCelebration(String goalId, long currentTick) {
        if (goalId == null || goalId.isBlank()) {
            return null;
        }
        if (currentTick - this.lastCelebrationTick < CELEBRATION_COOLDOWN) {
            return null;
        }
        this.lastCelebrationTick = currentTick;
        return "goal:celebrate:" + goalId;
    }

    public String emitGoalComplete(String goalId, long currentTick) {
        if (triggerCelebration(goalId, currentTick) == null) {
            return null;
        }
        return "task:goal_complete:name=" + goalId + ":celebration=true";
    }
}
