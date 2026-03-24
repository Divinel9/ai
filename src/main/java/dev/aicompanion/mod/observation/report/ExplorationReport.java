package dev.aicompanion.mod.observation.report;

import java.util.List;

public record ExplorationReport(String focus, int discoveries, int riskScore, String outlook) {
    public static ExplorationReport compile(String focus, int discoveries, int riskScore, List<String> findings) {
        String normalizedFocus = ObservationReportSupport.normalize(focus);
        int safeDiscoveries = Math.max(0, discoveries);
        int safeRisk = Math.max(0, Math.min(100, riskScore));
        String outlook = safeRisk >= 70 ? "hazardous" : (safeDiscoveries >= 3 ? "promising" : "routine");
        if (findings != null && ObservationReportSupport.join(findings, 1).contains("structure")) {
            outlook = "promising";
        }
        return new ExplorationReport(normalizedFocus, safeDiscoveries, safeRisk, outlook);
    }

    public String statusCode() {
        return "observation:report:exploration:focus=" + this.focus + ":discoveries=" + this.discoveries + ":risk=" + this.riskScore + ":outlook=" + this.outlook;
    }

    public String summary() {
        return "focus=" + this.focus + ",discoveries=" + this.discoveries + ",outlook=" + this.outlook;
    }
}
