package dev.aicompanion.mod.task.learning;

public final class GrowthReporter {
    public String summarize(double initial, double current) {
        int initialPct = (int) Math.round(initial * 100.0D);
        int currentPct = (int) Math.round(current * 100.0D);
        return "learning:growth:initial=" + initialPct + ":current=" + currentPct + ":improvement=" + (currentPct - initialPct);
    }

    public String report(int level, int totalExperience, int tasksCompleted) {
        return "learning:growth:level=" + Math.max(0, level)
            + ":xp=" + Math.max(0, totalExperience)
            + ":tasks=" + Math.max(0, tasksCompleted);
    }

    public String getGrowthTrend(int recentCompletions, int previousCompletions) {
        if (recentCompletions > previousCompletions) {
            return "IMPROVING";
        }
        if (recentCompletions < previousCompletions) {
            return "DECLINING";
        }
        return "STABLE";
    }

    public int getNextMilestone(int current) {
        int normalized = Math.max(0, current);
        int milestone = ((normalized / 100) + 1) * 100;
        return milestone - normalized;
    }
}
