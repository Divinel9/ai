package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatShieldControllerTest {
    @Test
    void raisesShieldForProjectilePressure() {
        CombatShieldController controller = new CombatShieldController();

        CombatShieldController.ShieldPlan plan = controller.plan(
            "minecraft:skeleton",
            4.0D,
            true,
            false,
            true,
            0,
            0,
            false
        );

        assertTrue(plan.shouldRaise());
        assertEquals("combat:shield:raised", plan.summaryCode());
    }

    @Test
    void releasesShieldWhenPressureDrops() {
        CombatShieldController controller = new CombatShieldController();

        CombatShieldController.ShieldPlan plan = controller.plan(
            "minecraft:zombie",
            9.0D,
            false,
            false,
            true,
            0,
            10,
            false
        );

        assertTrue(plan.shouldRelease());
    }
}
