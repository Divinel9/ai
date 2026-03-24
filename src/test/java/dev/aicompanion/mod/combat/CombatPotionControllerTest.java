package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatPotionControllerTest {
    @Test
    void plansFireResistanceInNetherCombat() {
        CombatPotionController controller = new CombatPotionController();

        CombatPotionController.PotionPlan plan = controller.plan(
            true,
            true,
            false,
            false,
            false,
            6.0D,
            1,
            1,
            0,
            0,
            0
        );

        assertTrue(plan.shouldUse());
        assertEquals("fire_resistance_potion", plan.inventoryTarget());
    }

    @Test
    void plansSplashPotionForCrowdPressure() {
        CombatPotionController controller = new CombatPotionController();

        CombatPotionController.PotionPlan plan = controller.plan(
            true,
            false,
            false,
            true,
            true,
            4.0D,
            4,
            0,
            0,
            0,
            1
        );

        assertTrue(plan.shouldUse());
        assertTrue(plan.splash());
    }
}
