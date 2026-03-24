package dev.aicompanion.mod.gather;

final class TradeVillagerReputation {
    String emitCode(String villagerId, int successfulTrades, int failedTrades, boolean heroEffect) {
        int score = Math.max(0, successfulTrades * 12 - failedTrades * 8 + (heroEffect ? 10 : 0));
        return "trade:reputation:villager=" + (villagerId == null || villagerId.isBlank() ? "villager" : villagerId.toLowerCase(java.util.Locale.ROOT))
            + ":score=" + score
            + ":hero=" + heroEffect;
    }
}
