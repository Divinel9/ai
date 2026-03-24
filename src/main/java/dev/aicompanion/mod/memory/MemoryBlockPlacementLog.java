package dev.aicompanion.mod.memory;

public final class MemoryBlockPlacementLog {
    public String build(MemorySystem memorySystem) {
        int placements = MemoryAdvancedReportSupport.countByTokens(memorySystem, "placed", "build:", "block");
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, "placed", "build:", "block");
        return "memory:block_placement:placements=" + placements + ":positions=" + positions + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "placed", "build:", "block");
    }
}
