package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

final class FarmingAchievements {
    static final int ACHIEVEMENT_FIRST_HARVEST = 1;
    private static final int ACHIEVEMENT_HUNDRED_HARVESTS = 100;
    private static final int ACHIEVEMENT_MASTER_FARMER = 500;

    private final Set<String> unlockedAchievements = new LinkedHashSet<>();

    boolean checkAchievement(String achievementId, Map<String, Integer> stats) {
        if (achievementId == null || achievementId.isBlank() || stats == null) {
            return false;
        }
        String normalizedId = achievementId.toLowerCase(java.util.Locale.ROOT);
        int harvests = stats.getOrDefault("harvests", 0);
        int fields = stats.getOrDefault("fields", 0);
        boolean unlocked = switch (normalizedId) {
            case "first_harvest" -> harvests >= ACHIEVEMENT_FIRST_HARVEST;
            case "hundred_harvests" -> harvests >= ACHIEVEMENT_HUNDRED_HARVESTS;
            case "master_farmer" -> harvests >= ACHIEVEMENT_MASTER_FARMER && fields >= 3;
            default -> false;
        };
        if (unlocked) {
            unlockedAchievements.add(normalizedId);
        }
        return unlocked;
    }

    Set<String> getUnlockedAchievements() {
        return Set.copyOf(unlockedAchievements);
    }

    String emitCode(String achievementId, boolean unlocked) {
        String normalized = achievementId == null || achievementId.isBlank() ? "achievement" : achievementId.toLowerCase(java.util.Locale.ROOT);
        return "farm:achievement:id=" + normalized + ":unlocked=" + unlocked;
    }
}
