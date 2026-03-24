package dev.aicompanion.mod.dialogue;

public final class SurvivalTipGenerator {
    public TipLine tip(boolean lowFood, boolean night, boolean hostileNearby) {
        String focus = hostileNearby ? "safety" : lowFood ? "food" : night ? "shelter" : "steady";
        String message = "dialogue:survival_tip:focus=" + focus;
        return new TipLine(message, focus);
    }

    public record TipLine(String message, String focus) {
    }
}
