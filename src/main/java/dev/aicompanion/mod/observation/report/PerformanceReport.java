package dev.aicompanion.mod.observation.report;

public record PerformanceReport(String activity, int score, int consistency, String grade) {
    public static PerformanceReport compile(String activity, int score, int consistency) {
        int safeScore = Math.max(0, Math.min(100, score));
        String grade = safeScore >= 90 ? "s" : (safeScore >= 75 ? "a" : (safeScore >= 60 ? "b" : "c"));
        return new PerformanceReport(ObservationReportSupport.normalize(activity), safeScore, Math.max(0, Math.min(100, consistency)), grade);
    }

    public String statusCode() {
        return "observation:report:performance:activity=" + this.activity + ":score=" + this.score + ":consistency=" + this.consistency + ":grade=" + this.grade;
    }

    public String summary() {
        return "activity=" + this.activity + ",score=" + this.score + ",grade=" + this.grade;
    }
}
