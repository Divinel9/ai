package dev.aicompanion.mod.gather;

final class TradeCropCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(String cropType, int stock, int farmers) {
        return "trade:crop_cycle:crop=" + GatherStringSupport.normalize(cropType, "wheat")
            + ":stock=" + Math.max(0, stock)
            + ":farmers=" + Math.max(0, farmers)
            + ":batches=" + this.advancedCoordinator.cycleBatches(stock, 22);
    }
}
