package dev.aicompanion.mod.gather;

final class TradeIronCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int iron, int smiths) {
        return "trade:iron_cycle:stock=" + Math.max(0, iron)
            + ":smiths=" + Math.max(0, smiths)
            + ":batches=" + this.advancedCoordinator.cycleBatches(iron, 4);
    }
}
