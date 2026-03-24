package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.GroupFormationManager;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class CombatFormationControllerTest {
    @Test
    void plansDefensiveRangedFormationWhenOwnerIsFragile() {
        CombatFormationController controller = new CombatFormationController();

        CombatFormationController.FormationPlan plan = controller.planFormation(
            Vec3d.ZERO,
            Vec3d.ZERO,
            new Vec3d(10.0D, 0.0D, 0.0D),
            GroupFormationManager.CombatRole.RANGED,
            true,
            3,
            0.8D
        );

        assertTrue(plan.defensive());
        assertEquals(GroupFormationManager.CombatRole.RANGED, plan.role());
        assertEquals(new Vec3d(-4.0D, 0.0D, 0.0D), plan.anchor());
    }

    @Test
    void appliesFormationForCrowdPressure() {
        CombatFormationController controller = new CombatFormationController();

        assertTrue(controller.shouldApplyFormation(4, false, "surround"));
    }
}
