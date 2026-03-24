package dev.aicompanion.mod.task.learning;

public final class LearningTimeAllocator {
    public long allocateTicks(String actionId, TimeEfficiencyTracker tracker) {
        return "night".equals(tracker == null ? "day" : tracker.getOptimalTime(actionId)) ? 1800L : 1200L;
    }

    public String allocate(int availableTicks, int pendingTasks, double urgency) {
        double learningPercent = getLearningPercent(urgency);
        int clampedTicks = Math.max(0, availableTicks);
        int learningTicks = (int) Math.round(clampedTicks * learningPercent);
        int executionTicks = Math.max(0, clampedTicks - learningTicks);
        return "learning:allocation:learning_ticks=" + learningTicks
            + ":execution_ticks=" + executionTicks
            + ":pending=" + Math.max(0, pendingTasks);
    }

    public double getLearningPercent(double urgency) {
        double clampedUrgency = Math.max(0.0D, Math.min(1.0D, urgency));
        return 0.40D - (clampedUrgency * 0.30D);
    }
}
