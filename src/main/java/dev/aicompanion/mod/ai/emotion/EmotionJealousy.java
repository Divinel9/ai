package dev.aicompanion.mod.ai.emotion;

public final class EmotionJealousy {
    public JealousyState evaluate(boolean rivalNearby, long ignoredTicks, boolean attentionShifted) {
        double intensity = rivalNearby ? 0.4D : 0.1D;
        intensity += attentionShifted ? 0.4D : 0.0D;
        intensity += Math.min(0.3D, Math.max(0.0D, ignoredTicks / 6000.0D));
        return new JealousyState(Math.min(1.0D, intensity), intensity >= 0.6D);
    }

    public record JealousyState(double intensity, boolean shouldSeekAttention) {
    }
}
