package dev.aicompanion.mod.dialogue;

public final class VillagerTipGenerator {
    public TipLine tip(boolean librarianSeen, boolean discountActive, boolean zombieCurePossible) {
        String focus = discountActive ? "bulk_trade" : zombieCurePossible ? "cure" : librarianSeen ? "books" : "restock";
        String message = "dialogue:villager_tip:focus=" + focus;
        return new TipLine(message, focus);
    }

    public record TipLine(String message, String focus) {
    }
}
