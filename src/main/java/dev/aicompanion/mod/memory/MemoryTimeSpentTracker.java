package dev.aicompanion.mod.memory;

public final class MemoryTimeSpentTracker {
    public String build(MemorySystem memorySystem) {
        long earliest = MemoryAdvancedReportSupport.earliestTick(memorySystem);
        long latest = MemoryAdvancedReportSupport.latestTick(memorySystem);
        long span = Math.max(0L, latest - earliest);
        return "memory:time_spent:events=" + (memorySystem == null ? 0 : memorySystem.getTotalCount()) + ":span_ticks=" + span + ":days=" + (span / 24000L);
    }
}
