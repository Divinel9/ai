package dev.aicompanion.mod.task.evaluation;

public record TaskScore(String taskId, int score, String grade, boolean success) {
    public TaskScore {
        taskId = taskId == null ? "" : taskId;
        score = Math.max(0, score);
        grade = grade == null ? "F" : grade;
    }

    public static int calculate(boolean completed, long durationTicks, int resourcesUsed, int quality) {
        int score = completed ? 60 : 20;
        score += Math.max(0, Math.min(30, quality));
        score -= Math.max(0, (int) Math.min(25L, Math.max(0L, durationTicks) / 40L));
        score -= Math.max(0, Math.min(20, resourcesUsed * 2));
        return Math.max(0, Math.min(100, score));
    }

    public static String getGrade(int score) {
        if (score >= 95) {
            return "S";
        }
        if (score >= 80) {
            return "A";
        }
        if (score >= 60) {
            return "B";
        }
        if (score >= 40) {
            return "C";
        }
        if (score >= 20) {
            return "D";
        }
        return "F";
    }

    public static double getEfficiency(long duration, long expectedDuration) {
        if (expectedDuration <= 0L) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(2.0D, expectedDuration / (double) Math.max(1L, duration)));
    }
}
