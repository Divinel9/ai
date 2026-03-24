package dev.aicompanion.mod.dialogue;

public final class TradingCommentary {
    public TradingLine comment(String villagerRole, int offerQuality, int emeralds, boolean restockSoon) {
        String focus = offerQuality >= 8 ? "premium" : restockSoon ? "wait_restock" : emeralds <= 0 ? "budget" : "trade";
        String message = "dialogue:trade:role=" + sanitize(villagerRole) + ":quality=" + offerQuality + ":focus=" + focus;
        return new TradingLine(message, focus, restockSoon);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "villager" : value.trim().toLowerCase();
    }

    public record TradingLine(String message, String focus, boolean restockSoon) {
    }
}
