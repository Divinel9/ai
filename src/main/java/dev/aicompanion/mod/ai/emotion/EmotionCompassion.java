package dev.aicompanion.mod.ai.emotion;

public final class EmotionCompassion {
    public CompassionState evaluate(double targetHealthRatio, boolean nonHostile, boolean canIntervene) {
        double intensity = Math.max(0.0D, (1.0D - Math.max(0.0D, Math.min(1.0D, targetHealthRatio))) * 0.6D);
        intensity += nonHostile ? 0.25D : 0.0D;
        intensity += canIntervene ? 0.15D : 0.0D;
        return new CompassionState(Math.min(1.0D, intensity), canIntervene && intensity >= 0.5D);
    }

    public record CompassionState(double intensity, boolean assist) {
    }
}
