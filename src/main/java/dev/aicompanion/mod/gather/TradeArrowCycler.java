package dev.aicompanion.mod.gather;

final class TradeArrowCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int arrows, int fletchers) {
        return "trade:arrow_cycle:arrows=" + Math.max(0, arrows)
            + ":fletchers=" + Math.max(0, fletchers)
            + ":batches=" + this.advancedCoordinator.cycleBatches(arrows, 16);
    }
}
