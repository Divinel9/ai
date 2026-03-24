package dev.aicompanion.mod.memory;

public final class MemoryCraftingHistory {
    public String build(MemorySystem memorySystem) {
        int crafts = MemoryAdvancedReportSupport.countByTokens(memorySystem, "craft", "crafted", "recipe");
        String latest = MemoryAdvancedReportSupport.latestSummary(memorySystem, "craft", "crafted", "recipe");
        return "memory:crafting_history:crafts=" + crafts + ":latest=" + latest + ":positions=" + MemoryAdvancedReportSupport.uniquePositions(memorySystem, "craft", "crafted", "recipe");
    }
}
