package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeAchievementsTest {
    @Test
    void testCheckAchievement() {
        TradeAchievements achievements = new TradeAchievements();

        assertTrue(achievements.checkAchievement("trader_100", Map.of("trades", 100)));
        assertEquals("trade:achievement:id=trader_100:unlocked=true", achievements.emitCode("trader_100", true));
    }
}
