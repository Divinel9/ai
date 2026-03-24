package dev.aicompanion.mod.gather;

final class TradeSupplyDemandAnalyzer {
    private final TradeSupplyDemandTracker tradeSupplyDemandTracker = new TradeSupplyDemandTracker();

    String emitCode(String itemType, int supply, int demand) {
        this.tradeSupplyDemandTracker.trackSupply(itemType, supply);
        this.tradeSupplyDemandTracker.trackDemand(itemType, demand);
        return this.tradeSupplyDemandTracker.emitCode(itemType);
    }
}
