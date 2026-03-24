package dev.aicompanion.mod.observation.report;

public record RelationshipReport(String partner, int trustScore, int interactions, String mood) {
    public static RelationshipReport compile(String partner, int trustScore, int interactions) {
        int safeTrust = Math.max(0, Math.min(100, trustScore));
        String mood = safeTrust >= 75 ? "close" : (safeTrust >= 45 ? "cooperative" : "distant");
        return new RelationshipReport(ObservationReportSupport.normalize(partner), safeTrust, Math.max(0, interactions), mood);
    }

    public String statusCode() {
        return "observation:report:relationship:partner=" + this.partner + ":trust=" + this.trustScore + ":interactions=" + this.interactions + ":mood=" + this.mood;
    }

    public String summary() {
        return "partner=" + this.partner + ",trust=" + this.trustScore + ",mood=" + this.mood;
    }
}
