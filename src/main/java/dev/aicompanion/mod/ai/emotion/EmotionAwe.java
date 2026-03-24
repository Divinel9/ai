package dev.aicompanion.mod.ai.emotion;

public final class EmotionAwe {
    public AweState evaluate(double structureScale, boolean ancientStructure, double rarityScore) {
        double intensity = Math.min(1.0D, Math.max(0.0D, (structureScale / 128.0D) + (ancientStructure ? 0.3D : 0.0D) + rarityScore));
        return new AweState(intensity, intensity >= 0.75D);
    }

    public record AweState(double intensity, boolean stunned) {
    }
}
