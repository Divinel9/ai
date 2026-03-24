package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class FarmingAchievementsTest {
    @Test
    void testCheckAchievement() {
        FarmingAchievements achievements = new FarmingAchievements();

        boolean unlocked = achievements.checkAchievement("first_harvest", Map.of("harvests", 1));

        assertTrue(unlocked);
        assertEquals(1, achievements.getUnlockedAchievements().size());
    }
}
