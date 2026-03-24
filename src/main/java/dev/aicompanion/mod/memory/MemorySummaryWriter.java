package dev.aicompanion.mod.memory;

public final class MemorySummaryWriter {
    public String build(MemorySystem memorySystem) {
        int total = memorySystem == null ? 0 : memorySystem.getTotalCount();
        String latest = MemoryAdvancedReportSupport.latestSummary(memorySystem);
        return "memory:summary_writer:total=" + total + ":latest=" + latest + ":mood=" + (memorySystem == null ? "none" : MemoryAdvancedReportSupport.normalizeToken(memorySystem.getCurrentMood()));
    }
}
