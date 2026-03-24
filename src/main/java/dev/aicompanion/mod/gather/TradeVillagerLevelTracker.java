package dev.aicompanion.mod.gather;

final class TradeVillagerLevelTracker {
    String emitCode(String profession, int tradesCompleted) {
        int level = Math.min(5, 1 + Math.max(0, tradesCompleted) / 10);
        return "trade:villager_level:profession=" + GatherStringSupport.normalize(profession, "villager")
            + ":trades=" + Math.max(0, tradesCompleted)
            + ":level=" + level;
    }
}
