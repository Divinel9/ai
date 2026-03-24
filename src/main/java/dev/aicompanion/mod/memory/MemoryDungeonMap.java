package dev.aicompanion.mod.memory;

public final class MemoryDungeonMap {
    public String build(MemorySystem memorySystem) {
        int dungeons = MemoryAdvancedReportSupport.countByTokens(memorySystem, "dungeon", "spawner", "crypt");
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, "dungeon", "spawner", "crypt");
        return "memory:dungeon_map:count=" + dungeons + ":hotspot=" + hotspot + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "dungeon", "spawner", "crypt");
    }
}
