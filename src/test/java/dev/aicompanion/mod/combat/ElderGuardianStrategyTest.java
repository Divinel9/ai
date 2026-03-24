package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.ElderGuardianStrategy;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class ElderGuardianStrategyTest {
    private final ElderGuardianStrategy strategy = new ElderGuardianStrategy();

    @Test
    void miningFatigueWithMilkPrefersImmediateCleanse() {
        ElderGuardianStrategy.ElderGuardianTacticalPlan plan = this.strategy.analyze(
            true,
            true,
            false,
            true,
            false,
            true,
            0.85D
        );

        assertTrue(plan.cleanseFatigue());
        assertTrue(plan.underwaterEngage());
        assertEquals("combat:elder_guardian:milk_cleanse", plan.summaryCode());
    }

    @Test
    void lowAirForcesSurfaceReset() {
        ElderGuardianStrategy.ElderGuardianTacticalPlan plan = this.strategy.analyze(
            false,
            true,
            true,
            false,
            false,
            true,
            0.75D
        );

        assertFalse(plan.cleanseFatigue());
        assertTrue(plan.surfaceReset());
        assertEquals("combat:elder_guardian:surface_reset", plan.summaryCode());
    }

    @Test
    void underwaterEngagementKeepsRangedStandoff() {
        ElderGuardianStrategy.ElderGuardianTacticalPlan plan = this.strategy.analyze(
            false,
            true,
            false,
            false,
            true,
            true,
            0.90D
        );

        assertTrue(plan.underwaterEngage());
        assertEquals(ElderGuardianStrategy.UNDERWATER_KITE_DISTANCE, plan.preferredDistance(), 1.0E-6D);
        assertEquals("bow", plan.preferredWeapon());
        assertEquals("combat:elder_guardian:underwater_kite", plan.summaryCode());
    }

    @Test
    void surfaceResetMovementClimbsUpward() {
        ElderGuardianStrategy.ElderGuardianTacticalPlan plan = this.strategy.analyze(
            false,
            true,
            true,
            false,
            false,
            false,
            0.70D
        );

        Vec3d target = this.strategy.chooseMovementTarget(
            new Vec3d(3.0D, 50.0D, 7.0D),
            new Vec3d(10.0D, 45.0D, 10.0D),
            plan
        );

        assertEquals(3.0D, target.x, 1.0E-6D);
        assertEquals(58.0D, target.y, 1.0E-6D);
        assertEquals(7.0D, target.z, 1.0E-6D);
    }
}
