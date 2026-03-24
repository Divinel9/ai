package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LoyaltyScoreCalculatorTest {
    @Test
    void testLoyaltyCalculation() {
        assertTrue(new LoyaltyScoreCalculator().calculateLoyalty(80.0D, 70.0D, 24_000L, 5) > 50.0D);
    }

    @Test
    void testLoyaltyBehaviorModifier() {
        assertTrue(new LoyaltyScoreCalculator().getLoyaltyBehaviorModifier(90.0D) > 1.0D);
    }
}
