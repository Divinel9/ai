package dev.aicompanion.mod.observation;

public record AuroraDetector(boolean visible, int intensity, int hueBand, int durationEstimate) {
    public static AuroraDetector detect(boolean night, boolean clearSky, int magneticVariance) {
        boolean visible = night && clearSky && magneticVariance >= 60;
        int intensity = visible ? Math.max(20, magneticVariance) : 0;
        int hueBand = visible ? Math.max(1, magneticVariance / 20) : 0;
        int duration = visible ? 200 + magneticVariance : 0;
        return new AuroraDetector(visible, intensity, hueBand, duration);
    }

    public String statusCode() {
        return "observation:aurora:visible=" + this.visible + ":intensity=" + this.intensity + ":hue_band=" + this.hueBand + ":duration=" + this.durationEstimate;
    }

    public String summary() {
        return "visible=" + this.visible + ",intensity=" + this.intensity;
    }
}
