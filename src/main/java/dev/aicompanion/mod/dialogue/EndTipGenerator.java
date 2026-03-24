package dev.aicompanion.mod.dialogue;

public final class EndTipGenerator {
    public TipLine tip(boolean dragonAlive, boolean crystalAlive, boolean voidRisk) {
        String focus = crystalAlive ? "break_crystals" : voidRisk ? "edge_safety" : dragonAlive ? "timing" : "loot";
        String message = "dialogue:end_tip:focus=" + focus;
        return new TipLine(message, focus);
    }

    public record TipLine(String message, String focus) {
    }
}
