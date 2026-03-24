package dev.aicompanion.mod.ai.emotion;

public final class EmotionRelief {
    public ReliefState evaluate(boolean dangerGone, double recoveredHealthRatio, long safeTicks) {
        double intensity = dangerGone ? 0.4D : 0.0D;
        intensity += Math.max(0.0D, Math.min(0.4D, recoveredHealthRatio * 0.4D));
        intensity += Math.min(0.2D, safeTicks / 1200.0D);
        return new ReliefState(Math.min(1.0D, intensity), dangerGone && safeTicks >= 200L);
    }

    public record ReliefState(double intensity, boolean exhale) {
    }
}
