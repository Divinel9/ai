package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillStats;

public final class SkillLevel {
    private static final int[] LEVEL_UP_THRESHOLDS = {5, 15, 30, 50};

    public enum Level {
        NOVICE,
        BEGINNER,
        INTERMEDIATE,
        ADVANCED,
        EXPERT
    }

    public Level getLevelFor(String skillName, SkillLibrary library) {
        SkillStats stats = library == null ? null : library.statsSnapshot().get(skillName);
        int successCount = stats == null ? 0 : stats.successCount();
        if (successCount >= LEVEL_UP_THRESHOLDS[3]) {
            return Level.EXPERT;
        }
        if (successCount >= LEVEL_UP_THRESHOLDS[2]) {
            return Level.ADVANCED;
        }
        if (successCount >= LEVEL_UP_THRESHOLDS[1]) {
            return Level.INTERMEDIATE;
        }
        if (successCount >= LEVEL_UP_THRESHOLDS[0]) {
            return Level.BEGINNER;
        }
        return Level.NOVICE;
    }
}
