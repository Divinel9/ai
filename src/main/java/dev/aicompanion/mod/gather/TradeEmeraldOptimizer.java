package dev.aicompanion.mod.gather;

final class TradeEmeraldOptimizer {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int current, int projected, boolean canFarm) {
        return "trade:emerald_optimize:" + this.advancedCoordinator.emeraldCode(current, projected, canFarm);
    }
}
