package dev.aicompanion.mod.memory;

public final class MemoryCompanionDiary {
    public String build(MemorySystem memorySystem) {
        String mood = memorySystem == null ? "neutral" : MemoryAdvancedReportSupport.normalizeToken(memorySystem.getCurrentMood());
        String latest = MemoryAdvancedReportSupport.latestSummary(memorySystem);
        return "memory:companion_diary:mood=" + mood + ":entries=" + (memorySystem == null ? 0 : memorySystem.getTotalCount()) + ":latest=" + latest;
    }
}
