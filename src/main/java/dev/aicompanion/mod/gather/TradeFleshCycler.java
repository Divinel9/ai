package dev.aicompanion.mod.gather;

final class TradeFleshCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int rottenFlesh, int clerics) {
        return "trade:flesh_cycle:stock=" + Math.max(0, rottenFlesh)
            + ":clerics=" + Math.max(0, clerics)
            + ":batches=" + this.advancedCoordinator.cycleBatches(rottenFlesh, 32);
    }
}
