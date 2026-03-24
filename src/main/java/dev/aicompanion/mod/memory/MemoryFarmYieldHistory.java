package dev.aicompanion.mod.memory;

public final class MemoryFarmYieldHistory {
    public String build(MemorySystem memorySystem) {
        int harvests = MemoryAdvancedReportSupport.countByTokens(memorySystem, "farm", "harvest", "crop", "wheat", "carrot", "potato");
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, "farm", "harvest", "crop", "wheat", "carrot", "potato");
        return "memory:farm_yield:harvests=" + harvests + ":positions=" + positions + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "farm", "harvest", "crop", "wheat", "carrot", "potato");
    }
}
