package dev.aicompanion.mod.ai.emotion;

public final class EmotionLoneliness {
    public LonelinessState evaluate(long ownerAbsentTicks, int nearbyAllies, boolean heardRecentVoice) {
        double intensity = Math.min(1.0D, Math.max(0.0D, ownerAbsentTicks / 12000.0D));
        intensity -= Math.min(0.4D, nearbyAllies * 0.15D);
        intensity -= heardRecentVoice ? 0.2D : 0.0D;
        double clamped = Math.max(0.0D, intensity);
        return new LonelinessState(clamped, clamped >= 0.5D);
    }

    public record LonelinessState(double intensity, boolean seekOwner) {
    }
}
