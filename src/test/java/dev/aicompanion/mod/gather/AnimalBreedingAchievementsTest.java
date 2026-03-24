package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalBreedingAchievementsTest {
    @Test
    void testCheckAchievement() {
        AnimalBreedingAchievements achievements = new AnimalBreedingAchievements();

        assertTrue(achievements.checkAchievement("first_breed", Map.of("cow", 1)));
        assertFalse(achievements.checkAchievement("master_breeder", Map.of("cow", 10, "sheep", 8)));
    }
}
