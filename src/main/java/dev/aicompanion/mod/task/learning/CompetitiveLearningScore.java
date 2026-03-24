package dev.aicompanion.mod.task.learning;

import java.util.Map;

public final class CompetitiveLearningScore {
    public static final int COMPETITIVE_BONUS = 5;

    public int calculateCompetitiveScore(Map<String, Integer> companionSkills, Map<String, Integer> playerEstimatedSkills) {
        if (companionSkills == null || companionSkills.isEmpty()) {
            return 0;
        }
        Map<String, Integer> safePlayerSkills = playerEstimatedSkills == null ? Map.of() : playerEstimatedSkills;
        int score = 0;
        for (Map.Entry<String, Integer> entry : companionSkills.entrySet()) {
            int companionLevel = Math.max(0, entry.getValue());
            int playerLevel = Math.max(0, safePlayerSkills.getOrDefault(entry.getKey(), 0));
            score += Math.max(0, companionLevel - playerLevel);
            if (companionLevel > playerLevel) {
                score += COMPETITIVE_BONUS;
            }
        }
        return score;
    }
}
