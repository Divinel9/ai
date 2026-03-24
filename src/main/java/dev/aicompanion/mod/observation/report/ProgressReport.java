package dev.aicompanion.mod.observation.report;

public record ProgressReport(String objective, int percent, int stepsCompleted, String pace) {
    public static ProgressReport compile(String objective, int percent, int stepsCompleted) {
        int safePercent = Math.max(0, Math.min(100, percent));
        String pace = safePercent >= 75 ? "ahead" : (safePercent >= 35 ? "steady" : "slow");
        return new ProgressReport(ObservationReportSupport.normalize(objective), safePercent, Math.max(0, stepsCompleted), pace);
    }

    public String statusCode() {
        return "observation:report:progress:objective=" + this.objective + ":percent=" + this.percent + ":steps=" + this.stepsCompleted + ":pace=" + this.pace;
    }

    public String summary() {
        return "objective=" + this.objective + ",percent=" + this.percent + ",pace=" + this.pace;
    }
}
