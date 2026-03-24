package dev.aicompanion.mod.gather;

final class TradeClericEmeraldFarm {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int rottenFlesh, int redstone, int gold) {
        int stock = Math.max(0, rottenFlesh) + Math.max(0, redstone) + Math.max(0, gold);
        return "trade:cleric_farm:stock=" + stock
            + ":batches=" + this.advancedCoordinator.cycleBatches(stock, 32)
            + ":emeralds=" + Math.max(0, stock / 16);
    }
}
