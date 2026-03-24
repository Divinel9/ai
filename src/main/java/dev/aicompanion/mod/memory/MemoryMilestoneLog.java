package dev.aicompanion.mod.memory;

public final class MemoryMilestoneLog {
    public String build(MemorySystem memorySystem) {
        int achievements = memorySystem == null ? 0 : memorySystem.checkAchievements().size();
        int important = memorySystem == null ? 0 : (int) memorySystem.snapshot().stream().filter(event -> event.importance() >= 4).count();
        return "memory:milestone_log:achievements=" + achievements + ":important=" + important + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem);
    }
}
