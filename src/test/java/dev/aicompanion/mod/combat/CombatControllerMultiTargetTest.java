package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatControllerMultiTargetTest {
    @Test
    void creeperGetsHigherPriorityThanZombie() {
        double creeperScore = CombatController.scoreTargetForTest(
            "creeper",
            true,
            false,
            4.0D,
            4.0D,
            true,
            false,
            true,
            0.8D,
            "",
            "",
            0,
            20.0F
        );
        double zombieScore = CombatController.scoreTargetForTest(
            "zombie",
            true,
            false,
            4.0D,
            4.0D,
            true,
            false,
            true,
            0.8D,
            "",
            "",
            0,
            20.0F
        );

        assertTrue(creeperScore > zombieScore);
    }

    @Test
    void lowHealthAmplifiesCreeperPriority() {
        double healthyScore = CombatController.scoreTargetForTest(
            "creeper",
            true,
            false,
            6.0D,
            6.0D,
            true,
            false,
            true,
            0.8D,
            "",
            "",
            0,
            20.0F
        );
        double lowHealthScore = CombatController.scoreTargetForTest(
            "creeper",
            true,
            false,
            6.0D,
            6.0D,
            true,
            false,
            true,
            0.8D,
            "",
            "",
            0,
            5.0F
        );

        assertTrue(lowHealthScore > healthyScore);
    }

    @Test
    void targetLockKeepsCurrentTargetWhileTicksRemain() {
        assertTrue(CombatController.shouldKeepLockedTargetForTest(true, true, 2));
        assertTrue(!CombatController.shouldKeepLockedTargetForTest(true, true, 0));
        assertTrue(!CombatController.shouldKeepLockedTargetForTest(true, false, 2));
        assertTrue(!CombatController.shouldKeepLockedTargetForTest(false, true, 2));
    }
}
