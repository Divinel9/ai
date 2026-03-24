package dev.aicompanion.mod.observation.report;

public record BuildingReport(String structure, int progress, int stability, String phase) {
    public static BuildingReport compile(String structure, int progress, int stability) {
        int safeProgress = Math.max(0, Math.min(100, progress));
        int safeStability = Math.max(0, Math.min(100, stability));
        String phase = safeProgress >= 100 ? "complete" : (safeProgress >= 50 ? "framing" : "planning");
        return new BuildingReport(ObservationReportSupport.normalize(structure), safeProgress, safeStability, phase);
    }

    public String statusCode() {
        return "observation:report:building:structure=" + this.structure + ":progress=" + this.progress + ":stability=" + this.stability + ":phase=" + this.phase;
    }

    public String summary() {
        return "structure=" + this.structure + ",progress=" + this.progress + ",phase=" + this.phase;
    }
}
