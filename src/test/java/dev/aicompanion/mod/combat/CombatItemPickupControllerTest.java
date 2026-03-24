package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatItemPickupControllerTest {
    @Test
    void collectsOnlyWhenAreaIsSafe() {
        CombatItemPickupController controller = new CombatItemPickupController();

        CombatItemPickupController.PickupPlan collect = controller.plan(true, 0, false, true);
        CombatItemPickupController.PickupPlan defer = controller.plan(true, 2, false, true);

        assertTrue(collect.shouldCollect());
        assertFalse(defer.shouldCollect());
        assertEquals("combat:item_pickup:defer", defer.summaryCode());
    }
}
