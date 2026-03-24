package dev.aicompanion.mod.gather;

final class TradeEmeraldFarmCycle {
    private final TradeEmeraldPlanner tradeEmeraldPlanner = new TradeEmeraldPlanner();

    String emitCode(int emeralds, int projected, boolean canFarm) {
        return "trade:emerald_cycle:" + this.tradeEmeraldPlanner.emitCode(this.tradeEmeraldPlanner.plan(emeralds, projected, canFarm));
    }
}
