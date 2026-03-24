package dev.aicompanion.mod.observation.report;

public record WeeklyReport(String focus, int completedDays, int momentum, String trend) {
    public static WeeklyReport compile(String focus, int completedDays, int momentum) {
        int safeMomentum = Math.max(0, Math.min(100, momentum));
        String trend = safeMomentum >= 70 ? "rising" : (safeMomentum >= 40 ? "stable" : "slow");
        return new WeeklyReport(ObservationReportSupport.normalize(focus), Math.max(0, completedDays), safeMomentum, trend);
    }

    public String statusCode() {
        return "observation:report:weekly:focus=" + this.focus + ":completed_days=" + this.completedDays + ":momentum=" + this.momentum + ":trend=" + this.trend;
    }

    public String summary() {
        return "focus=" + this.focus + ",momentum=" + this.momentum + ",trend=" + this.trend;
    }
}
