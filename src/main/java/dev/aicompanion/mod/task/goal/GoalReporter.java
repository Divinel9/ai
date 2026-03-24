package dev.aicompanion.mod.task.goal;

import java.util.ArrayList;
import java.util.List;

public final class GoalReporter {
    static final float PROGRESS_CHANGE_THRESHOLD = 0.05f;
    static final int GOAL_REPORT_INTERVAL = 1200;
    static final int REPORT_INTERVAL = 12000;
    private long lastReportTick;
    private final java.util.Map<String, Double> lastReportedProgress = new java.util.HashMap<>();

    public List<String> generateReport(GoalTracker tracker, long currentTick) {
        if (tracker == null || currentTick - this.lastReportTick < REPORT_INTERVAL) {
            return List.of();
        }
        this.lastReportTick = currentTick;
        List<String> reports = new ArrayList<>();
        for (LongTermGoal goal : tracker.getActiveGoals()) {
            reports.add("goal:report:" + goal.goalId() + ":" + Math.round(goal.progress() * 100.0D) + "%");
        }
        return List.copyOf(reports);
    }

    public List<String> generateProgressCodes(GoalTracker tracker, long currentTick) {
        if (tracker == null || currentTick - this.lastReportTick < GOAL_REPORT_INTERVAL) {
            return List.of();
        }
        this.lastReportTick = currentTick;
        List<String> reports = new ArrayList<>();
        for (LongTermGoal goal : tracker.getActiveGoals()) {
            double progress = goal.progress();
            double previous = this.lastReportedProgress.getOrDefault(goal.goalId(), -1.0D);
            if (previous >= 0.0D && Math.abs(progress - previous) < PROGRESS_CHANGE_THRESHOLD) {
                continue;
            }
            this.lastReportedProgress.put(goal.goalId(), progress);
            reports.add("task:goal_progress:name=" + goal.goalId() + ":progress=" + Math.round(progress * 100.0D));
        }
        return List.copyOf(reports);
    }
}
