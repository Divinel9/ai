package dev.aicompanion.mod.memory;

public final class MemoryFavoriteLocation {
    public String build(MemorySystem memorySystem) {
        String favorite = MemoryAdvancedReportSupport.busiestBucket(memorySystem);
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem);
        return "memory:favorite_location:favorite=" + favorite + ":positions=" + positions + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem);
    }
}
