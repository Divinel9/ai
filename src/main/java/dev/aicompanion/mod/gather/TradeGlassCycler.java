package dev.aicompanion.mod.gather;

final class TradeGlassCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int glass, int librarians) {
        return "trade:glass_cycle:glass=" + Math.max(0, glass)
            + ":librarians=" + Math.max(0, librarians)
            + ":batches=" + this.advancedCoordinator.cycleBatches(glass, 4);
    }
}
