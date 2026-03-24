package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatHealingControllerTest {
    @Test
    void prefersMilkForDangerousStatusEffects() {
        CombatHealingController controller = new CombatHealingController();

        CombatHealingController.HealingPlan plan = controller.plan(
            8.0D,
            20.0D,
            true,
            true,
            1,
            1,
            2,
            4
        );

        assertTrue(plan.shouldHeal());
        assertEquals("milk_bucket", plan.inventoryTarget());
        assertTrue(plan.clearsStatus());
    }

    @Test
    void usesFoodOnlyWhenPressureIsLower() {
        CombatHealingController controller = new CombatHealingController();

        CombatHealingController.HealingPlan plan = controller.plan(
            10.0D,
            20.0D,
            false,
            false,
            0,
            0,
            0,
            3
        );

        assertTrue(plan.shouldHeal());
        assertEquals("food", plan.inventoryTarget());
    }
}
