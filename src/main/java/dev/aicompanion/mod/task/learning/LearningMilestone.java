package dev.aicompanion.mod.task.learning;

public final class LearningMilestone {
    public String milestone(String type, int value) {
        return "learning:milestone:type=" + (type == null ? "unknown" : type) + ":value=" + Math.max(0, value);
    }

    public boolean checkMilestone(int totalLearned, int streak) {
        return totalLearned >= 10 && (isMilestone(totalLearned) || streak >= 10);
    }

    public String getMilestoneLevel(int total) {
        if (total >= 500) {
            return "MASTER";
        }
        if (total >= 100) {
            return "EXPERT";
        }
        if (total >= 50) {
            return "APPRENTICE";
        }
        return "NOVICE";
    }

    public String emitCode(String level, int total) {
        String safeLevel = level == null || level.isBlank() ? "NOVICE" : level;
        return "learning:milestone:level=" + safeLevel.toLowerCase() + ":total=" + Math.max(0, total);
    }

    private static boolean isMilestone(int total) {
        return total == 10 || total == 50 || total == 100 || total == 500;
    }
}
