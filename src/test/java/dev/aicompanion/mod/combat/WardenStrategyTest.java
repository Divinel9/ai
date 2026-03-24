package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.WardenStrategy;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class WardenStrategyTest {
    private final WardenStrategy strategy = new WardenStrategy();

    @Test
    void sonicThreatForcesImmediateEvasion() {
        WardenStrategy.WardenTacticalPlan plan = this.strategy.analyze(
            10.0D,
            20,
            false,
            true,
            true,
            false,
            0.90D
        );

        assertTrue(plan.evadeSonic());
        assertTrue(plan.sneak());
        assertEquals(WardenStrategy.WARDEN_SONIC_DODGE_DISTANCE, plan.preferredDistance(), 1.0E-6D);
        assertEquals("combat:warden:sonic_evade", plan.summaryCode());
    }

    @Test
    void darknessPressurePrefersRetreatAndCleanseReadiness() {
        WardenStrategy.WardenTacticalPlan plan = this.strategy.analyze(
            18.0D,
            45,
            true,
            false,
            true,
            true,
            0.55D
        );

        assertTrue(plan.cleanseDarkness());
        assertTrue(plan.sneak());
        assertEquals("bow", plan.preferredWeapon());
        assertEquals("combat:warden:darkness_retreat", plan.summaryCode());
    }

    @Test
    void highAngerKeepsWideRetreatEvenWithoutSonicCharge() {
        WardenStrategy.WardenTacticalPlan plan = this.strategy.analyze(
            16.0D,
            100,
            false,
            false,
            false,
            false,
            0.80D
        );

        assertFalse(plan.cleanseDarkness());
        assertTrue(plan.hardRetreat());
        assertTrue(plan.sneak());
        assertEquals("none", plan.preferredWeapon());
        assertEquals(WardenStrategy.WARDEN_SONIC_DODGE_DISTANCE, plan.preferredDistance(), 1.0E-6D);
    }

    @Test
    void sonicMovementTargetRetreatsAndStrafes() {
        WardenStrategy.WardenTacticalPlan plan = this.strategy.analyze(
            9.0D,
            30,
            false,
            true,
            true,
            false,
            0.90D
        );

        Vec3d target = this.strategy.chooseMovementTarget(
            new Vec3d(0.0D, 64.0D, 0.0D),
            new Vec3d(10.0D, 64.0D, 0.0D),
            plan
        );

        assertEquals(-4.0D, target.x, 1.0E-6D);
        assertEquals(64.0D, target.y, 1.0E-6D);
        assertEquals(-3.0D, target.z, 1.0E-6D);
    }
}
