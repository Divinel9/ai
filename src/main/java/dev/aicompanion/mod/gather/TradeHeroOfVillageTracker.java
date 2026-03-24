package dev.aicompanion.mod.gather;

final class TradeHeroOfVillageTracker {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(boolean active, long duration) {
        return this.advancedCoordinator.heroCode(active, duration);
    }
}
