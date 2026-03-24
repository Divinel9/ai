package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class BreakthroughDetector {
    public static final int BREAKTHROUGH_JUMP_THRESHOLD = 10;
    private static final float MINIMUM_PREVIOUS_RATE = 0.5f;
    private static final float COMBAT_BREAKTHROUGH_MULTIPLIER = 1.1f;

    public boolean isBreakthrough(String skillName, int levelJump, float previousRate) {
        int safeJump = Math.max(0, levelJump);
        float safePreviousRate = Math.max(0.0f, previousRate);
        float adjustedThreshold = BREAKTHROUGH_JUMP_THRESHOLD;
        if (normalize(skillName).contains("combat")) {
            adjustedThreshold *= COMBAT_BREAKTHROUGH_MULTIPLIER;
        }
        return safeJump >= adjustedThreshold && safePreviousRate <= MINIMUM_PREVIOUS_RATE;
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
