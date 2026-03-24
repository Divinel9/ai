package dev.aicompanion.mod.memory;

public final class MemoryDeathMap {
    public String build(MemorySystem memorySystem) {
        int deaths = MemoryAdvancedReportSupport.countByTokens(memorySystem, "death", "died", "respawn", "failed");
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, "death", "died", "respawn", "failed");
        String latest = MemoryAdvancedReportSupport.latestSummary(memorySystem, "death", "died", "respawn", "failed");
        return "memory:death_map:deaths=" + deaths + ":hotspot=" + hotspot + ":latest=" + latest;
    }
}
