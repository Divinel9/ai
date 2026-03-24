package dev.aicompanion.mod.observation;

public record MagneticFieldSimulator(String headingBias, int deviation, int compassStability, int anomalyLevel) {
    public static MagneticFieldSimulator simulate(int northPull, int deviation) {
        String heading = deviation <= 10 ? "stable_north" : (deviation <= 30 ? "drifting" : "distorted");
        int stability = Math.max(0, Math.min(100, northPull - deviation));
        int anomaly = Math.max(0, Math.min(100, deviation * 3));
        return new MagneticFieldSimulator(heading, Math.max(0, deviation), stability, anomaly);
    }

    public String statusCode() {
        return "observation:magnetic_field:bias=" + this.headingBias + ":deviation=" + this.deviation + ":stability=" + this.compassStability + ":anomaly=" + this.anomalyLevel;
    }

    public String summary() {
        return "bias=" + this.headingBias + ",anomaly=" + this.anomalyLevel;
    }
}
