package dev.aicompanion.mod.memory;

public final class MemoryAchievementTracker {
    public AchievementReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new AchievementReport(0, "none", "memory:achievement:count=0:latest=none");
        }
        java.util.List<String> achievements = memorySystem.checkAchievements();
        String latest = achievements.isEmpty() ? "none" : achievements.get(achievements.size() - 1).toLowerCase(java.util.Locale.ROOT);
        String statusCode = "memory:achievement:count=" + achievements.size()
            + ":latest=" + latest;
        return new AchievementReport(achievements.size(), latest, statusCode);
    }

    public record AchievementReport(int count, String latest, String statusCode) {
        public AchievementReport {
            count = Math.max(0, count);
            latest = latest == null || latest.isBlank() ? "none" : latest;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:achievement:count=0:latest=none"
                : statusCode;
        }
    }
}
