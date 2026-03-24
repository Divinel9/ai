package dev.aicompanion.mod.task.learning;

import java.util.Optional;

public final class LearningMilestoneNotifier {
    public static final int MILESTONE_CHECK_INTERVAL = 600;
    public static final int MAX_MILESTONES_PER_DAY = 5;
    public static final int CELEBRATION_DURATION_TICKS = 60;
    public static final int MILESTONE_INTERVALS = 25;
    private int milestonesToday;
    private long lastMilestoneDay = -1L;

    public Optional<String> checkMilestone(String skillName, int oldLevel, int newLevel) {
        return checkMilestone(skillName, oldLevel, newLevel, 0L, false, false);
    }

    public Optional<String> checkMilestone(String skillName, int oldLevel, int newLevel, long gameTick, boolean perfectSuccess, boolean newStrategy) {
        resetDayIfNeeded(gameTick);
        if (this.milestonesToday >= MAX_MILESTONES_PER_DAY) {
            return Optional.empty();
        }
        int safeOldLevel = Math.max(0, oldLevel);
        int safeNewLevel = Math.max(0, newLevel);
        String normalizedSkill = normalize(skillName);
        if (perfectSuccess) {
            this.milestonesToday++;
            return Optional.of("learning:milestone:skill=" + normalizedSkill + ":type=perfect_success");
        }
        if (newStrategy) {
            this.milestonesToday++;
            return Optional.of("learning:milestone:skill=" + normalizedSkill + ":type=new_strategy");
        }
        if (safeNewLevel <= safeOldLevel) {
            return Optional.empty();
        }
        int oldBucket = safeOldLevel / MILESTONE_INTERVALS;
        int newBucket = safeNewLevel / MILESTONE_INTERVALS;
        if (newBucket <= oldBucket) {
            return Optional.empty();
        }
        this.milestonesToday++;
        return Optional.of("learning:milestone:skill=" + normalizedSkill + ":level=" + (newBucket * MILESTONE_INTERVALS));
    }

    private void resetDayIfNeeded(long gameTick) {
        long currentDay = Math.max(0L, gameTick / 24000L);
        if (currentDay != this.lastMilestoneDay) {
            this.lastMilestoneDay = currentDay;
            this.milestonesToday = 0;
        }
    }

    private static String normalize(String skillName) {
        return skillName == null || skillName.isBlank()
            ? "unknown"
            : skillName.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
