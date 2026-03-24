package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionImpactWeightCalculatorTest {
    @Test
    void testImpactCalculation() {
        double impact = new EmotionImpactWeightCalculator().calculateImpact("combat.start", 20.0D, 0.5D);
        assertTrue(impact > 8.0D);
    }
}
