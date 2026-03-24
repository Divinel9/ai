package dev.aicompanion.mod.observation.report;

public record CombatReport(String target, int engagements, int threatScore, String outcome) {
    public static CombatReport compile(String target, int engagements, int threatScore, boolean winning) {
        return new CombatReport(
            ObservationReportSupport.normalize(target),
            Math.max(0, engagements),
            Math.max(0, Math.min(100, threatScore)),
            winning ? "advantage" : (threatScore >= 70 ? "retreat" : "contested")
        );
    }

    public String statusCode() {
        return "observation:report:combat:target=" + this.target + ":engagements=" + this.engagements + ":threat=" + this.threatScore + ":outcome=" + this.outcome;
    }

    public String summary() {
        return "target=" + this.target + ",threat=" + this.threatScore + ",outcome=" + this.outcome;
    }
}
