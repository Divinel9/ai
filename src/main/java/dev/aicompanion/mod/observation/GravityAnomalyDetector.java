package dev.aicompanion.mod.observation;

public record GravityAnomalyDetector(boolean anomalyDetected, int drift, int voidExposure, int instability) {
    public static GravityAnomalyDetector detect(boolean inEndDimension, int voidExposure, int drift) {
        int instability = Math.max(0, Math.min(100, (inEndDimension ? 30 : 0) + voidExposure * 10 + drift * 5));
        return new GravityAnomalyDetector(instability >= 50, Math.max(0, drift), Math.max(0, voidExposure), instability);
    }

    public String statusCode() {
        return "observation:gravity_anomaly:detected=" + this.anomalyDetected + ":drift=" + this.drift + ":void_exposure=" + this.voidExposure + ":instability=" + this.instability;
    }

    public String summary() {
        return "detected=" + this.anomalyDetected + ",instability=" + this.instability;
    }
}
