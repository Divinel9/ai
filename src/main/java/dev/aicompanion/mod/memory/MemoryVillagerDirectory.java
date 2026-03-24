package dev.aicompanion.mod.memory;

public final class MemoryVillagerDirectory {
    public String build(MemorySystem memorySystem) {
        int villagers = MemoryAdvancedReportSupport.countByTokens(memorySystem, "villager", "merchant", "trade");
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, "villager", "merchant", "trade");
        return "memory:villager_directory:mentions=" + villagers + ":positions=" + positions + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "villager", "merchant", "trade");
    }
}
