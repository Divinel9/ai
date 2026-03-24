package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatWeaponSwapControllerTest {
    @Test
    void swapsToBowForRangedCreeperPressure() {
        CombatWeaponSwapController controller = new CombatWeaponSwapController();

        CombatWeaponSwapController.WeaponSwapPlan plan = controller.plan(
            "bow",
            "sword",
            "minecraft:creeper",
            8.0D,
            true,
            true,
            false,
            true,
            false,
            false,
            true,
            0L,
            40L
        );

        assertTrue(plan.shouldSwap());
        assertEquals("bow", plan.desiredWeapon());
    }

    @Test
    void holdsSwordWhenAlreadyInCloseRange() {
        CombatWeaponSwapController controller = new CombatWeaponSwapController();

        CombatWeaponSwapController.WeaponSwapPlan plan = controller.plan(
            "sword",
            "sword",
            "minecraft:zombie",
            2.0D,
            true,
            true,
            true,
            true,
            false,
            false,
            true,
            0L,
            40L
        );

        assertEquals("sword", plan.desiredWeapon());
        assertTrue(!plan.shouldSwap());
    }
}
