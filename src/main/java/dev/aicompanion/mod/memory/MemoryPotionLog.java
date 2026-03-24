package dev.aicompanion.mod.memory;

public final class MemoryPotionLog {
    public String build(MemorySystem memorySystem) {
        int entries = MemoryAdvancedReportSupport.countByTokens(memorySystem, "potion", "brew", "brewing");
        return "memory:potion_log:entries=" + entries + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "potion", "brew", "brewing") + ":positions=" + MemoryAdvancedReportSupport.uniquePositions(memorySystem, "potion", "brew", "brewing");
    }
}
