package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatTrapControllerTest {
    @Test
    void deploysTntTrapForCrowds() {
        CombatTrapController controller = new CombatTrapController();

        CombatTrapController.TrapPlan plan = controller.plan(
            true,
            5,
            false,
            false,
            false,
            false,
            false,
            1,
            0
        );

        assertTrue(plan.shouldDeploy());
        assertEquals("tnt", plan.inventoryTarget());
    }

    @Test
    void avoidsExistingTrap() {
        CombatTrapController controller = new CombatTrapController();

        CombatTrapController.TrapPlan plan = controller.plan(
            true,
            1,
            true,
            false,
            false,
            false,
            false,
            0,
            0
        );

        assertTrue(plan.shouldAvoid());
    }
}
