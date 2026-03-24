package dev.aicompanion.mod.observation.report;

public record GatheringReport(String resource, int collected, int efficiency, String status) {
    public static GatheringReport compile(String resource, int collected, int requested) {
        int safeCollected = Math.max(0, collected);
        int safeRequested = Math.max(1, requested);
        int efficiency = Math.max(0, Math.min(100, (int) Math.round((safeCollected * 100.0D) / safeRequested)));
        String status = efficiency >= 100 ? "complete" : (efficiency >= 60 ? "steady" : "starting");
        return new GatheringReport(ObservationReportSupport.normalize(resource), safeCollected, efficiency, status);
    }

    public String statusCode() {
        return "observation:report:gathering:resource=" + this.resource + ":collected=" + this.collected + ":efficiency=" + this.efficiency + ":status=" + this.status;
    }

    public String summary() {
        return "resource=" + this.resource + ",efficiency=" + this.efficiency + ",status=" + this.status;
    }
}
