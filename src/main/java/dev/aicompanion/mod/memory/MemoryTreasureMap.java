package dev.aicompanion.mod.memory;

public final class MemoryTreasureMap {
    public String build(MemorySystem memorySystem) {
        int finds = MemoryAdvancedReportSupport.countByTokens(memorySystem, "treasure", "loot", "buried", "chest");
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, "treasure", "loot", "buried", "chest");
        return "memory:treasure_map:finds=" + finds + ":hotspot=" + hotspot + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "treasure", "loot", "buried", "chest");
    }
}
