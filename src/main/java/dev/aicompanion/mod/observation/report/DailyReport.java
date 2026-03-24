package dev.aicompanion.mod.observation.report;

public record DailyReport(String focus, int completedActions, int dangerMoments, String tone) {
    public static DailyReport compile(String focus, int completedActions, int dangerMoments) {
        int safeDanger = Math.max(0, dangerMoments);
        String tone = safeDanger >= 3 ? "tense" : (completedActions >= 4 ? "productive" : "quiet");
        return new DailyReport(ObservationReportSupport.normalize(focus), Math.max(0, completedActions), safeDanger, tone);
    }

    public String statusCode() {
        return "observation:report:daily:focus=" + this.focus + ":completed=" + this.completedActions + ":danger=" + this.dangerMoments + ":tone=" + this.tone;
    }

    public String summary() {
        return "focus=" + this.focus + ",completed=" + this.completedActions + ",tone=" + this.tone;
    }
}
