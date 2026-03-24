package dev.aicompanion.mod.dialogue;

public final class PotionAdviceGenerator {
    public AdviceLine advise(boolean enteringNether, boolean bossFight, boolean lowHealth) {
        String focus = lowHealth ? "healing" : enteringNether ? "fire_resistance" : bossFight ? "strength" : "utility";
        String message = "dialogue:potion_advice:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
