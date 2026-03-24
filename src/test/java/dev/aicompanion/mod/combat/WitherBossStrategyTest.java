package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.WitherBossStrategy;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class WitherBossStrategyTest {
    private final WitherBossStrategy strategy = new WitherBossStrategy();

    @Test
    void phaseOnePrefersRangedKitingAndShieldedSkullDodge() {
        WitherBossStrategy.WitherTacticalPlan plan = this.strategy.analyze(
            0.75D,
            6.0D,
            2,
            true,
            true,
            true,
            true,
            0.85D
        );

        assertFalse(plan.phase2());
        assertTrue(plan.dodgeSkulls());
        assertEquals("bow", plan.preferredWeapon());
        assertTrue(plan.raiseShield());
        assertEquals("combat:wither:skull_dodge", plan.summaryCode());
    }

    @Test
    void phaseTwoSwitchesIntoMeleePressure() {
        WitherBossStrategy.WitherTacticalPlan plan = this.strategy.analyze(
            0.40D,
            8.0D,
            0,
            true,
            true,
            true,
            false,
            0.70D
        );

        assertTrue(plan.phase2());
        assertTrue(plan.closeForMelee());
        assertFalse(plan.backOff());
        assertEquals("sword", plan.preferredWeapon());
        assertEquals(WitherBossStrategy.PHASE2_MELEE_DISTANCE, plan.preferredDistance(), 1.0E-6D);
    }

    @Test
    void skullDodgeCreatesLateralMovementTarget() {
        WitherBossStrategy.WitherTacticalPlan plan = this.strategy.analyze(
            0.80D,
            7.0D,
            1,
            true,
            true,
            false,
            true,
            0.90D
        );

        Vec3d target = this.strategy.chooseMovementTarget(
            new Vec3d(0.0D, 64.0D, 0.0D),
            new Vec3d(10.0D, 64.0D, 0.0D),
            Vec3d.ZERO,
            plan
        );

        assertEquals(0.0D, target.x, 1.0E-6D);
        assertEquals(64.0D, target.y, 1.0E-6D);
        assertEquals(WitherBossStrategy.SKULL_DODGE_OFFSET, Math.abs(target.z), 1.0E-6D);
    }

    @Test
    void phaseTwoApproachStopsAtMeleeDistance() {
        WitherBossStrategy.WitherTacticalPlan plan = this.strategy.analyze(
            0.45D,
            10.0D,
            0,
            true,
            false,
            true,
            false,
            0.80D
        );

        Vec3d target = this.strategy.chooseMovementTarget(
            new Vec3d(10.0D, 64.0D, 0.0D),
            new Vec3d(0.0D, 64.0D, 0.0D),
            Vec3d.ZERO,
            plan
        );

        assertEquals(WitherBossStrategy.PHASE2_MELEE_DISTANCE, target.x, 1.0E-6D);
        assertEquals(64.0D, target.y, 1.0E-6D);
        assertEquals(0.0D, target.z, 1.0E-6D);
    }
}
