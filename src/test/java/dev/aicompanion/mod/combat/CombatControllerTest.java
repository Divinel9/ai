package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CombatControllerTest {
    @Test
    void testCombatStanceSwitching() {
        CombatController controller = new CombatController();
        controller.setCombatStance(CombatController.CombatStance.AGGRESSIVE);
        assertEquals(CombatController.CombatStance.AGGRESSIVE, controller.getCombatStance());
    }

    @Test
    void testStanceModifiers() {
        CombatController controller = new CombatController();
        CombatController.StanceModifier modifier = controller.getStanceModifier(CombatController.CombatStance.SUPPORT);
        assertEquals(8.0D, modifier.supportRange(), 1.0E-6D);
        assertTrue(modifier.defenseModifier() > 1.0D);
    }

    @Test
    void testEmergencyTeleport() {
        CombatController controller = new CombatController();
        BlockPos target = controller.emergencyTeleportToPlayer(new BlockPos(1, 64, 1), 0.1D);
        assertNotNull(target);
        assertEquals(new BlockPos(1, 65, 1), target);
    }

    @Test
    void testEmergencyTeleportCooldown() {
        CombatController controller = new CombatController();
        assertFalse(controller.canEmergencyTeleport(10L, 1000L));
        assertTrue(controller.canEmergencyTeleport(10L, 1300L));
    }
}
