package dev.aicompanion.mod.gather;

final class TradeCoalCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int coal, int smiths) {
        return "trade:coal_cycle:stock=" + Math.max(0, coal)
            + ":smiths=" + Math.max(0, smiths)
            + ":batches=" + this.advancedCoordinator.cycleBatches(coal, 15);
    }
}
