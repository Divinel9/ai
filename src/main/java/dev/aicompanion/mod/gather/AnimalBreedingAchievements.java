package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class AnimalBreedingAchievements {
    static final int ACHIEVEMENT_FIRST_BREED = 1;

    boolean checkAchievement(String achievementId, Map<String, Integer> breedingStats) {
        int totalBreeds = breedingStats == null ? 0 : breedingStats.values().stream().mapToInt(Integer::intValue).sum();
        return switch (normalize(achievementId)) {
            case "first_breed" -> totalBreeds >= ACHIEVEMENT_FIRST_BREED;
            case "small_ranch" -> totalBreeds >= 10;
            case "master_breeder" -> totalBreeds >= 25;
            default -> false;
        };
    }

    String emitCode(String achievementId, boolean unlocked) {
        return "animal:achievement:id=" + normalize(achievementId) + ":unlocked=" + unlocked;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "achievement" : value.toLowerCase(Locale.ROOT);
    }
}
