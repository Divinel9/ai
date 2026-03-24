package dev.aicompanion.mod.observation.report;

public record IncidentReport(String category, int severity, int affectedArea, String response) {
    public static IncidentReport compile(String category, int severity, int affectedArea) {
        int safeSeverity = Math.max(0, Math.min(100, severity));
        String response = safeSeverity >= 70 ? "urgent" : (safeSeverity >= 35 ? "monitor" : "logged");
        return new IncidentReport(ObservationReportSupport.normalize(category), safeSeverity, Math.max(0, affectedArea), response);
    }

    public String statusCode() {
        return "observation:report:incident:category=" + this.category + ":severity=" + this.severity + ":affected_area=" + this.affectedArea + ":response=" + this.response;
    }

    public String summary() {
        return "category=" + this.category + ",severity=" + this.severity + ",response=" + this.response;
    }
}
