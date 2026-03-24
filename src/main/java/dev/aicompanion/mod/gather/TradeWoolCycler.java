package dev.aicompanion.mod.gather;

final class TradeWoolCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(String color, int wool, int shepherds) {
        return "trade:wool_cycle:color=" + GatherStringSupport.normalize(color, "white")
            + ":wool=" + Math.max(0, wool)
            + ":shepherds=" + Math.max(0, shepherds)
            + ":batches=" + this.advancedCoordinator.cycleBatches(wool, 18);
    }
}
