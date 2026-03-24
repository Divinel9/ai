package dev.aicompanion.mod.task.difficulty;

public final class TaskDifficultyAdjuster {
    public static final int CONSECUTIVE_FAIL_THRESHOLD = 3;
    public static final float DIFFICULTY_STEP = 0.2f;

    public int getMaxDifficulty(double successRate) {
        if (successRate >= 0.9D) {
            return 5;
        }
        if (successRate >= 0.7D) {
            return 4;
        }
        if (successRate >= 0.5D) {
            return 3;
        }
        if (successRate >= 0.3D) {
            return 2;
        }
        return 1;
    }

    public boolean canAccept(int taskDifficulty, double successRate) {
        return taskDifficulty <= getMaxDifficulty(successRate);
    }

    public double adjustDifficulty(double currentDifficulty, int consecutiveFailures, int consecutiveSuccesses) {
        if (consecutiveFailures >= CONSECUTIVE_FAIL_THRESHOLD) {
            return Math.max(0.0D, currentDifficulty - DIFFICULTY_STEP);
        }
        if (consecutiveSuccesses >= CONSECUTIVE_FAIL_THRESHOLD) {
            return Math.min(1.0D, currentDifficulty + DIFFICULTY_STEP);
        }
        return currentDifficulty;
    }
}
