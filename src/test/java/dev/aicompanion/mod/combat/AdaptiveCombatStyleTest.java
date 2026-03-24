package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.AdaptiveCombatStyle;
import org.junit.jupiter.api.Test;

final class AdaptiveCombatStyleTest {
    @Test
    void testStyleAdjustment() {
        AdaptiveCombatStyle style = new AdaptiveCombatStyle();
        assertEquals("defensive", style.adjustStyle("zombie", 0.2D));
        assertEquals("aggressive", style.adjustStyle("zombie", 0.8D));
    }

    @Test
    void testDifficultyAdjustment() {
        AdaptiveCombatStyle style = new AdaptiveCombatStyle();
        assertEquals("aggressive", style.adjustDifficulty(8, 2));
        assertEquals("defensive", style.adjustDifficulty(2, 8));
    }

    @Test
    void testAdaptiveEngageDistance() {
        AdaptiveCombatStyle style = new AdaptiveCombatStyle();
        assertEquals(10.0D, style.getAdaptiveEngageDistance("creeper", 1.0D), 1.0E-6D);
    }

    @Test
    void testAggressionLevelRange() {
        AdaptiveCombatStyle style = new AdaptiveCombatStyle();
        style.setAggressionLevel(15);
        assertEquals(10, style.getAggressionLevel());
    }

    @Test
    void testAggressionBasedEngagement() {
        AdaptiveCombatStyle style = new AdaptiveCombatStyle();
        assertTrue(style.shouldEngage(8, 2, 0.5D));
        assertFalse(style.shouldEngage(2, 3, 0.4D));
    }
}
