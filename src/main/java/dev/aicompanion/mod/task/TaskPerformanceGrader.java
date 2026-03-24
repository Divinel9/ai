package dev.aicompanion.mod.task;

public final class TaskPerformanceGrader {
    public Grade grade(TaskStatisticsCollector.StatsSnapshot statsSnapshot) {
        if (statsSnapshot == null) {
            return new Grade("c", 0);
        }
        int score = TaskRound2Support.clampPercent((int) Math.round(statsSnapshot.successRate() * 100.0D));
        String grade = score >= 90 ? "s" : (score >= 75 ? "a" : (score >= 60 ? "b" : "c"));
        return new Grade(grade, score);
    }

    public record Grade(String label, int score) {
        public String statusCode() {
            return "task:performance:grade=" + this.label + ":score=" + this.score;
        }
    }
}
