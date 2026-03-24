package dev.aicompanion.mod.ai.emotion;

public final class EmotionFrustration {
    public FrustrationState track(int failedAttempts, boolean progressBlocked, boolean interrupted) {
        double intensity = Math.min(1.0D, (Math.max(0, failedAttempts) * 0.12D) + (progressBlocked ? 0.3D : 0.0D) + (interrupted ? 0.2D : 0.0D));
        return new FrustrationState(intensity, intensity >= 0.6D);
    }

    public record FrustrationState(double intensity, boolean needsReset) {
    }
}
