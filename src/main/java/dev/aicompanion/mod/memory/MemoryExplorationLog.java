package dev.aicompanion.mod.memory;

public final class MemoryExplorationLog {
    public String build(MemorySystem memorySystem) {
        int explores = MemoryAdvancedReportSupport.typeCount(memorySystem, MemoryEventType.EXPLORE) + MemoryAdvancedReportSupport.countByTokens(memorySystem, "explore", "discover", "travel");
        int positions = MemoryAdvancedReportSupport.uniquePositions(memorySystem, "explore", "discover", "travel");
        return "memory:exploration_log:entries=" + explores + ":positions=" + positions + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "explore", "discover", "travel");
    }
}
