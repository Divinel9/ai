package dev.aicompanion.mod.observation.report;

public record FarmingReport(String crop, int matureFields, int yieldScore, String readiness) {
    public static FarmingReport compile(String crop, int matureFields, int totalFields) {
        int safeTotal = Math.max(1, totalFields);
        int safeMature = Math.max(0, matureFields);
        int yield = Math.max(0, Math.min(100, (int) Math.round((safeMature * 100.0D) / safeTotal)));
        String readiness = yield >= 80 ? "harvest_ready" : (yield >= 40 ? "growing" : "early");
        return new FarmingReport(ObservationReportSupport.normalize(crop), safeMature, yield, readiness);
    }

    public String statusCode() {
        return "observation:report:farming:crop=" + this.crop + ":mature_fields=" + this.matureFields + ":yield=" + this.yieldScore + ":readiness=" + this.readiness;
    }

    public String summary() {
        return "crop=" + this.crop + ",yield=" + this.yieldScore + ",readiness=" + this.readiness;
    }
}
