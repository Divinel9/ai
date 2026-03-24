package dev.aicompanion.mod.memory;

public final class MemoryDangerousLocation {
    public String build(MemorySystem memorySystem) {
        int hazards = MemoryAdvancedReportSupport.typeCount(memorySystem, MemoryEventType.HAZARD) + MemoryAdvancedReportSupport.countByTokens(memorySystem, "danger", "hazard", "lava");
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, "danger", "hazard", "lava", "mob", "combat");
        return "memory:dangerous_location:hazards=" + hazards + ":hotspot=" + hotspot + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "danger", "hazard", "lava", "mob", "combat");
    }
}
