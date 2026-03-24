package dev.aicompanion.mod.ai.emotion;

public final class EmotionContentment {
    public ContentmentState evaluate(boolean goalComplete, boolean wellFed, boolean sheltered) {
        double intensity = (goalComplete ? 0.4D : 0.0D) + (wellFed ? 0.3D : 0.0D) + (sheltered ? 0.3D : 0.0D);
        return new ContentmentState(intensity, intensity >= 0.7D);
    }

    public record ContentmentState(double intensity, boolean settled) {
    }
}
