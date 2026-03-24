package dev.aicompanion.mod.gather;

final class TradePaperCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int paperStock, int librarians) {
        return "trade:paper_cycle:stock=" + Math.max(0, paperStock)
            + ":villagers=" + Math.max(0, librarians)
            + ":batches=" + this.advancedCoordinator.cycleBatches(paperStock, 24);
    }
}
