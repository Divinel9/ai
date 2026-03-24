package dev.aicompanion.mod.gather;

final class TradeGoldEconomy {
    static final int GOLD_NUGGETS_PER_INGOT = 9;

    int trackGoldReserve(int goldIngots, int goldNuggets) {
        return Math.max(0, goldIngots) * GOLD_NUGGETS_PER_INGOT + Math.max(0, goldNuggets);
    }

    int convertToEmeraldValue(int goldTotal) {
        return Math.max(0, goldTotal) / GOLD_NUGGETS_PER_INGOT;
    }

    String emitCode(int goldTotal) {
        return "trade:gold_economy:gold_total=" + Math.max(0, goldTotal) + ":emerald_value=" + convertToEmeraldValue(goldTotal);
    }
}
