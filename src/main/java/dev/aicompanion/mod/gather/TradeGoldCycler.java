package dev.aicompanion.mod.gather;

final class TradeGoldCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int goldIngots, int goldNuggets) {
        return "trade:gold_cycle:" + this.advancedCoordinator.goldCode(goldIngots, goldNuggets);
    }
}
