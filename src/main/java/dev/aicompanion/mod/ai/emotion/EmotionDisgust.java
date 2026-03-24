package dev.aicompanion.mod.ai.emotion;

public final class EmotionDisgust {
    public DisgustState evaluate(int rotSources, boolean standingInFilth, boolean spoiledFoodNearby) {
        double intensity = Math.min(1.0D, (rotSources * 0.1D) + (standingInFilth ? 0.4D : 0.0D) + (spoiledFoodNearby ? 0.3D : 0.0D));
        return new DisgustState(intensity, intensity >= 0.5D);
    }

    public record DisgustState(double intensity, boolean avoidant) {
    }
}
