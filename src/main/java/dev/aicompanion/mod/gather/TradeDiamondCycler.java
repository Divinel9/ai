package dev.aicompanion.mod.gather;

final class TradeDiamondCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int diamonds, int smiths) {
        return "trade:diamond_cycle:diamonds=" + Math.max(0, diamonds)
            + ":smiths=" + Math.max(0, smiths)
            + ":batches=" + this.advancedCoordinator.cycleBatches(diamonds, 1);
    }
}
