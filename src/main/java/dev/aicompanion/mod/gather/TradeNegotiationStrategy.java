package dev.aicompanion.mod.gather;

final class TradeNegotiationStrategy {
    String emitCode(String villagerId, int reputationScore, int stock, boolean urgentNeed) {
        String stance = urgentNeed ? "accept" : reputationScore >= 40 && stock > 0 ? "press_discount" : "probe";
        return "trade:negotiation:villager=" + (villagerId == null || villagerId.isBlank() ? "villager" : villagerId.toLowerCase(java.util.Locale.ROOT))
            + ":stance=" + stance
            + ":stock=" + Math.max(0, stock)
            + ":rep=" + Math.max(0, reputationScore);
    }
}
