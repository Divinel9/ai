package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class CombatRewardCalculatorTest {
    @Test
    void calculatesBossRewardFromPredictedLoot() {
        CombatRewardCalculator calculator = new CombatRewardCalculator();

        CombatRewardCalculator.RewardBreakdown reward = calculator.calculate(
            "minecraft:wither",
            1,
            300.0D,
            10.0D,
            120L,
            Map.of("nether_star", 1, "experience", 50)
        );

        assertEquals("wither", reward.hostileType());
        assertEquals(126, reward.estimatedXp());
        assertEquals(1, reward.itemCount());
        assertEquals("nether_star", reward.bestItemType());
        assertEquals("S", reward.grade());
        assertTrue(reward.rareReward());
    }

    @Test
    void fallsBackForOrdinaryMobRewards() {
        CombatRewardCalculator calculator = new CombatRewardCalculator();

        CombatRewardCalculator.RewardBreakdown reward = calculator.calculate(
            "minecraft:zombie",
            2,
            20.0D,
            25.0D,
            500L,
            Map.of()
        );

        assertEquals("zombie", reward.hostileType());
        assertEquals(9, reward.estimatedXp());
        assertEquals(0, reward.itemCount());
        assertEquals("experience", reward.bestItemType());
        assertEquals("D", reward.grade());
    }
}
