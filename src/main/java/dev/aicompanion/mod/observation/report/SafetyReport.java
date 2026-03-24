package dev.aicompanion.mod.observation.report;

public record SafetyReport(int threatScore, int darkSpots, int escapeRoutes, String state) {
    public static SafetyReport compile(int threatScore, int darkSpots, int escapeRoutes) {
        int safeThreat = Math.max(0, Math.min(100, threatScore));
        String state = safeThreat >= 70 ? "danger" : (darkSpots > 3 ? "watchful" : "stable");
        return new SafetyReport(safeThreat, Math.max(0, darkSpots), Math.max(0, escapeRoutes), state);
    }

    public String statusCode() {
        return "observation:report:safety:threat=" + this.threatScore + ":dark_spots=" + this.darkSpots + ":escape_routes=" + this.escapeRoutes + ":state=" + this.state;
    }

    public String summary() {
        return "threat=" + this.threatScore + ",dark_spots=" + this.darkSpots + ",state=" + this.state;
    }
}
