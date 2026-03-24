package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class ExpertiseStatusCodeGenerator {
    public static final int EXPERTISE_NOVICE_THRESHOLD = 20;
    private static final int EXPERTISE_ADEPT_THRESHOLD = 50;
    private static final int EXPERTISE_EXPERT_THRESHOLD = 80;

    public String generateStatusCode(String skillName, int level, String milestone) {
        String normalizedSkill = normalize(skillName);
        String normalizedMilestone = normalize(milestone);
        return "learning:expertise:skill=" + normalizedSkill
            + ":tier=" + tierFor(level)
            + ":level=" + Math.max(0, level)
            + ":milestone=" + normalizedMilestone;
    }

    private static String tierFor(int level) {
        if (level >= EXPERTISE_EXPERT_THRESHOLD) {
            return "expert";
        }
        if (level >= EXPERTISE_ADEPT_THRESHOLD) {
            return "adept";
        }
        if (level >= EXPERTISE_NOVICE_THRESHOLD) {
            return "novice";
        }
        return "untrained";
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.trim().toLowerCase(Locale.ROOT);
    }
}
