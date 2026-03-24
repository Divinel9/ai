package dev.aicompanion.mod.ai.emotion;

public final class EmotionPride {
    public PrideState evaluate(int achievementCount, boolean praised, int witnesses) {
        double intensity = Math.min(1.0D, (achievementCount * 0.08D) + (praised ? 0.25D : 0.0D) + (Math.min(witnesses, 4) * 0.1D));
        String source = praised ? "praise" : achievementCount > 0 ? "achievement" : "steady";
        return new PrideState(source, intensity, intensity >= 0.6D);
    }

    public record PrideState(String source, double intensity, boolean shareable) {
    }
}
