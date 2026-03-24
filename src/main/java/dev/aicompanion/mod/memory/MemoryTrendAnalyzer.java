package dev.aicompanion.mod.memory;

public final class MemoryTrendAnalyzer {
    public String build(MemorySystem memorySystem) {
        long latest = MemoryAdvancedReportSupport.latestTick(memorySystem);
        int recent = memorySystem == null ? 0 : memorySystem.queryByTimeRange(Math.max(0L, latest - 24000L), latest).size();
        int prior = memorySystem == null ? 0 : memorySystem.queryByTimeRange(Math.max(0L, latest - 48000L), Math.max(0L, latest - 24001L)).size();
        String trend = recent > prior ? "rising" : recent < prior ? "cooling" : "steady";
        return "memory:trend_analyzer:recent=" + recent + ":prior=" + prior + ":trend=" + trend;
    }
}
