package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilityAchievementsTest {
    @Test
    void testCheckAchievement() {
        UtilityAchievements achievements = new UtilityAchievements();
        assertTrue(achievements.checkAchievement("first_enchant", Map.of("enchants", 1)));
        assertEquals("utility:achievement:id=first_enchant:unlocked=true", achievements.emitCode("first_enchant", true));
    }
}
