package dev.aicompanion.mod.dialogue;

public final class NetherTipGenerator {
    public TipLine tip(boolean lavaNearby, boolean bastionNearby, boolean piglinNeutral) {
        String focus = lavaNearby ? "fire_safety" : bastionNearby ? "loot_careful" : piglinNeutral ? "barter" : "travel";
        String message = "dialogue:nether_tip:focus=" + focus;
        return new TipLine(message, focus);
    }

    public record TipLine(String message, String focus) {
    }
}
