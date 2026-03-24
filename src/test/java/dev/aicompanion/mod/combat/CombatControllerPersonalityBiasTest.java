package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatControllerPersonalityBiasTest {
    @Test void aggressiveStyleRewardsCloseTargets() {
        assertEquals(8.0D, CombatController.personalityStyleBonusForTest("aggressive", false, true, "zombie"));
    }

    @Test void defensiveStylePrioritizesOwnerThreats() {
        assertEquals(10.0D, CombatController.personalityStyleBonusForTest("defensive", true, false, "spider"));
    }

    @Test void protectiveStylePrefersOwnerProtection() {
        assertEquals(12.0D, CombatController.personalityStyleBonusForTest("protective", true, false, "skeleton"));
    }
}
