package dev.aicompanion.mod.gather;

final class TradeFarmerOptimizer {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(String cropType, int stock, boolean composterReady) {
        return "trade:farmer_optimize:crop=" + GatherStringSupport.normalize(cropType, "wheat")
            + ":stock=" + Math.max(0, stock)
            + ":composter=" + composterReady
            + ":batches=" + this.advancedCoordinator.cycleBatches(stock, 22);
    }
}
