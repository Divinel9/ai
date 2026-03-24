package dev.aicompanion.mod.dialogue;

public final class HungerCommentary {
    public HungerLine comment(double hungerRatio, boolean saturationLow, boolean foodAvailable) {
        String focus = hungerRatio < 0.2D ? "critical" : saturationLow ? "soon" : "stable";
        String message = "dialogue:hunger:ratio=" + String.format(java.util.Locale.ROOT, "%.2f", hungerRatio) + ":focus=" + focus;
        return new HungerLine(message, focus, foodAvailable && hungerRatio < 0.6D);
    }

    public record HungerLine(String message, String focus, boolean shouldEat) {
    }
}
