package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatItemUsage;
import org.junit.jupiter.api.Test;

final class CombatItemUsageTest {
    @Test
    void testPotionUse() {
        assertTrue(new CombatItemUsage().shouldUseNamedItem("potion", 0.35D));
    }

    @Test
    void testHealingPotionDecision() {
        assertTrue(new CombatItemUsage().shouldUseHealingPotion(0.3D));
        assertFalse(new CombatItemUsage().shouldUseHealingPotion(0.7D));
    }

    @Test
    void testStrengthPotionDecision() {
        assertTrue(new CombatItemUsage().shouldUseStrengthPotion(4, 0.8D));
        assertFalse(new CombatItemUsage().shouldUseStrengthPotion(2, 0.8D));
    }

    @Test
    void testCombatFoodDecision() {
        assertTrue(new CombatItemUsage().shouldEatFood(0.4D, 5, true));
        assertFalse(new CombatItemUsage().shouldEatFood(0.8D, 10, true));
    }
}
