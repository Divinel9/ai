package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class CombatDodgeControllerTest {
    @Test
    void analyzesProjectileThreatsIntoLateralDodge() {
        CombatDodgeController controller = new CombatDodgeController();

        CombatDodgeController.DodgePlan plan = controller.analyzeThreats(
            Vec3d.ZERO,
            List.of(new CombatDodgeController.ThreatSnapshot("arrow", new Vec3d(-4.0D, 0.0D, 0.0D), new Vec3d(1.0D, 0.0D, 0.0D))),
            null,
            false
        );

        assertTrue(plan.shouldDodge());
        assertEquals("arrow", plan.threatType());
        assertEquals(0.0D, plan.dodgeTarget().x, 0.0001D);
        assertEquals(2.5D, plan.dodgeTarget().z, 0.0001D);
    }

    @Test
    void prioritizesSonicThreatOverProjectiles() {
        CombatDodgeController controller = new CombatDodgeController();

        CombatDodgeController.DodgePlan plan = controller.analyzeThreats(
            Vec3d.ZERO,
            List.of(new CombatDodgeController.ThreatSnapshot("arrow", new Vec3d(-4.0D, 0.0D, 0.0D), new Vec3d(1.0D, 0.0D, 0.0D))),
            new Vec3d(4.0D, 0.0D, 0.0D),
            true
        );

        assertTrue(plan.shouldDodge());
        assertEquals("sonic", plan.threatType());
    }
}
