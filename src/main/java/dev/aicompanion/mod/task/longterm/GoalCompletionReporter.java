package dev.aicompanion.mod.task.longterm;

import java.util.List;
import java.util.Locale;

public final class GoalCompletionReporter {
    private static final int STATS_INCLUDE_THRESHOLD = 100;
    private static final int MAX_REPORT_LENGTH = 6;
    private static final int CELEBRATION_PARTICLE_COUNT = 10;
    private static final int EXCITEMENT_DURATION_TICKS = 600;
    private static final double MINOR_GOAL_TRUST_BONUS = 0.02D;
    private static final double MAJOR_GOAL_TRUST_BONUS = 0.05D;
    private static final double EPIC_GOAL_TRUST_BONUS = 0.1D;
    private static final int ACHIEVEMENTS_PER_LEVEL = 3;
    private static final int MAX_ACHIEVEMENT_LEVEL = 10;

    public String report(String goalType, String target, long durationTicks) {
        String safeType = sanitize(goalType);
        String safeTarget = sanitize(target);
        return "goal:completed:" + safeType + "=" + safeTarget + ":duration=" + Math.max(0L, durationTicks);
    }

    public String reportCelebration(String goalType, String target, long tick, int completedCount) {
        return "goal:celebrate:type="
            + sanitize(goalType)
            + ":target="
            + sanitize(target)
            + ":particles="
            + CELEBRATION_PARTICLE_COUNT
            + ":emotion="
            + getCompletionEmotion().name().toLowerCase(Locale.ROOT)
            + ":duration="
            + EXCITEMENT_DURATION_TICKS
            + ":level="
            + achievementLevel(completedCount);
    }

    public EmotionState getCompletionEmotion() {
        return EmotionState.EXCITED;
    }

    public String report(String goalType, boolean completed, long durationTicks, int attempts) {
        return "goal:report:type=" + sanitize(goalType)
            + ":completed=" + completed
            + ":duration=" + Math.max(0L, durationTicks)
            + ":attempts=" + Math.max(0, attempts);
    }

    public double getCompletionRate(int completed, int total) {
        if (total <= 0) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, Math.max(0, completed) / (double) total));
    }

    public long getAverageDuration(List<Long> durations) {
        if (durations == null || durations.isEmpty()) {
            return 0L;
        }
        long total = 0L;
        for (Long duration : durations) {
            total += duration == null ? 0L : Math.max(0L, duration);
        }
        return total / durations.size();
    }

    public String reportWithStats(String goalType, String target, long durationTicks, int collected, int attempted, List<Long> durations) {
        StringBuilder builder = new StringBuilder();
        builder.append("goal:report:type=")
            .append(sanitize(goalType))
            .append(":target=")
            .append(sanitize(target))
            .append(":duration=")
            .append(Math.max(0L, durationTicks))
            .append(":completion_rate=")
            .append(String.format(Locale.ROOT, "%.2f", getCompletionRate(Math.max(0, collected), Math.max(1, attempted))));
        if (durationTicks >= STATS_INCLUDE_THRESHOLD || getAverageDuration(durations) >= STATS_INCLUDE_THRESHOLD) {
            builder.append(":avg_duration=").append(getAverageDuration(durations));
        }
        builder.append(":emotion=").append(getCompletionEmotion().name().toLowerCase(Locale.ROOT));
        String[] parts = builder.toString().split(":");
        if (parts.length <= MAX_REPORT_LENGTH) {
            return builder.toString();
        }
        StringBuilder limited = new StringBuilder(parts[0]);
        for (int i = 1; i < MAX_REPORT_LENGTH; i++) {
            limited.append(':').append(parts[i]);
        }
        return limited.toString();
    }

    public double trustBonus(LongTermGoalManager.LongTermGoal goal) {
        if (goal == null) {
            return 0.0D;
        }
        return switch (goal.difficulty()) {
            case EASY -> MINOR_GOAL_TRUST_BONUS;
            case MEDIUM, HARD -> MAJOR_GOAL_TRUST_BONUS;
            case EPIC -> EPIC_GOAL_TRUST_BONUS;
        };
    }

    public int achievementLevel(int completedGoals) {
        if (completedGoals <= 0) {
            return 0;
        }
        return Math.min(MAX_ACHIEVEMENT_LEVEL, (int) Math.ceil(completedGoals / (double) ACHIEVEMENTS_PER_LEVEL));
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
