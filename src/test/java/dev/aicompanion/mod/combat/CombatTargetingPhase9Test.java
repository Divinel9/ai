package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatTargetingPhase9Test {
    @Test
    void priorityTargetTriplesMatchingThreatWeight() {
        assertEquals(36.0D, CombatController.priorityBonusForTest("creeper", "creeper", ""));
    }

    @Test
    void creeperFirstOutscoresLowerPriorityZombieEvenWhenZombieIsCloser() {
        double creeperScore = CombatController.scoreTargetForTest(
            "creeper",
            false,
            false,
            7.0D,
            6.0D,
            false,
            false,
            true,
            0.5D,
            "creeper",
            "",
            0,
            20.0F
        );
        double zombieScore = CombatController.scoreTargetForTest(
            "zombie",
            false,
            false,
            4.0D,
            4.0D,
            false,
            false,
            true,
            0.5D,
            "creeper",
            "",
            0,
            20.0F
        );

        assertTrue(creeperScore > zombieScore);
    }

    @Test
    void rangedPriorityOutscoresCloserZombie() {
        double skeletonScore = CombatController.scoreTargetForTest(
            "skeleton",
            false,
            false,
            8.0D,
            8.0D,
            false,
            false,
            true,
            0.5D,
            "",
            "ranged",
            0,
            20.0F
        );
        double zombieScore = CombatController.scoreTargetForTest(
            "zombie",
            false,
            false,
            4.0D,
            4.0D,
            false,
            false,
            true,
            0.5D,
            "",
            "ranged",
            0,
            20.0F
        );

        assertTrue(skeletonScore > zombieScore);
    }

    @Test
    void rangedModeIgnoresNonRangedThreats() {
        assertEquals(0.0D, CombatController.priorityBonusForTest("zombie", "", "ranged"));
    }

    @Test
    void unmatchedPriorityTargetDoesNotAddBonus() {
        assertEquals(0.0D, CombatController.priorityBonusForTest("spider", "creeper", ""));
    }
}
