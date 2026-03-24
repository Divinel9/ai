package dev.aicompanion.mod.task.learning;

public final class DailyLearningSummary {
    public String summarize(int insights, int improvedTasks) {
        return "learning:daily:new_insights=" + Math.max(0, insights) + ":improved_tasks=" + Math.max(0, improvedTasks);
    }

    public String summarize(int tasksCompleted, int tasksFailed, int newSkillsLearned, long dayNumber) {
        return "learning:daily:day=" + Math.max(0L, dayNumber)
            + ":completed=" + Math.max(0, tasksCompleted)
            + ":failed=" + Math.max(0, tasksFailed)
            + ":learned=" + Math.max(0, newSkillsLearned);
    }

    public double getGrowthRate(int learned, int attempted) {
        if (attempted <= 0) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, Math.max(0, learned) / (double) attempted));
    }

    public boolean wasProductiveDay(int completed, int failed) {
        return completed > failed;
    }
}
