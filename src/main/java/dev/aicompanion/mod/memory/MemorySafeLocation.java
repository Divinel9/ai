package dev.aicompanion.mod.memory;

public final class MemorySafeLocation {
    public String build(MemorySystem memorySystem) {
        int shelters = memorySystem == null ? 0 : memorySystem.findPointsOfInterest("shelter").size();
        String latest = MemoryAdvancedReportSupport.latestSummary(memorySystem, "safe", "shelter", "rest");
        return "memory:safe_location:shelters=" + shelters + ":latest=" + latest + ":favorite=" + MemoryAdvancedReportSupport.busiestBucket(memorySystem, "safe", "shelter", "rest");
    }
}
