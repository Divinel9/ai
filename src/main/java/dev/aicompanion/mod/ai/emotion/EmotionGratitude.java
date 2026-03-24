package dev.aicompanion.mod.ai.emotion;

public final class EmotionGratitude {
    private double totalGratitude;

    public GratitudeState record(String source, double supportValue, boolean repeatedSupport) {
        double gain = Math.max(0.0D, supportValue) * (repeatedSupport ? 1.25D : 1.0D);
        this.totalGratitude += gain;
        return new GratitudeState(source == null ? "unknown" : source, gain, this.totalGratitude);
    }

    public record GratitudeState(String source, double gain, double total) {
    }
}
