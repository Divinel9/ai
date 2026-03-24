package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LoyaltyRewardSystemTest {
    @Test
    void unlocksCombatAssistAtFriendTrust() {
        LoyaltyRewardSystem system = new LoyaltyRewardSystem();
        LoyaltyRewardSystem.RewardPlan plan = system.plan(60.0D, 50.0D, 24000L, 3);
        assertEquals("reward.combat_assist", plan.rewardCode());
        assertTrue(plan.loyaltyScore() > 0.0D);
    }
}
