package dev.aicompanion.mod.gather;

final class TradeTerracottaCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(String color, int stock, int masons) {
        return "trade:terracotta_cycle:color=" + GatherStringSupport.normalize(color, "plain")
            + ":stock=" + Math.max(0, stock)
            + ":masons=" + Math.max(0, masons)
            + ":batches=" + this.advancedCoordinator.cycleBatches(stock, 12);
    }
}
