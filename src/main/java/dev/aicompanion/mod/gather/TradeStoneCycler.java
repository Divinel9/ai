package dev.aicompanion.mod.gather;

final class TradeStoneCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(String stoneType, int stock, int masons) {
        return "trade:stone_cycle:type=" + GatherStringSupport.normalize(stoneType, "stone")
            + ":stock=" + Math.max(0, stock)
            + ":masons=" + Math.max(0, masons)
            + ":batches=" + this.advancedCoordinator.cycleBatches(stock, 20);
    }
}
