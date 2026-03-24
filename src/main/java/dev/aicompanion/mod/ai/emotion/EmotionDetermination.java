package dev.aicompanion.mod.ai.emotion;

public final class EmotionDetermination {
    public DeterminationState evaluate(int failureCount, boolean retrying, boolean supported) {
        double intensity = Math.min(1.0D, (Math.max(0, failureCount) * 0.08D) + (retrying ? 0.35D : 0.0D) + (supported ? 0.2D : 0.0D));
        return new DeterminationState(intensity, retrying && intensity >= 0.45D);
    }

    public record DeterminationState(double intensity, boolean pushForward) {
    }
}
