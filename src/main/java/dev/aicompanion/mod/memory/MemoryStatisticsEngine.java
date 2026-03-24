package dev.aicompanion.mod.memory;

public final class MemoryStatisticsEngine {
    public String build(MemorySystem memorySystem) {
        int total = memorySystem == null ? 0 : memorySystem.getTotalCount();
        int types = memorySystem == null ? 0 : memorySystem.getTypeDistribution().size();
        return "memory:statistics_engine:total=" + total + ":types=" + types + ":earliest=" + MemoryAdvancedReportSupport.earliestTick(memorySystem);
    }
}
