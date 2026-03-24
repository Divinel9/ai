package dev.aicompanion.mod.gather;

final class TradeFishCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(String fishType, int stock, int fishermen) {
        return "trade:fish_cycle:fish=" + GatherStringSupport.normalize(fishType, "cod")
            + ":stock=" + Math.max(0, stock)
            + ":fishermen=" + Math.max(0, fishermen)
            + ":batches=" + this.advancedCoordinator.cycleBatches(stock, 10);
    }
}
