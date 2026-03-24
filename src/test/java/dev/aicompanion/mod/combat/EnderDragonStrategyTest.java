package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.EnderDragonStrategy;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class EnderDragonStrategyTest {
    private final EnderDragonStrategy strategy = new EnderDragonStrategy();

    @Test
    void prioritizesEndCrystalsWhileDragonIsAirborne() {
        EnderDragonStrategy.DragonTacticalPlan plan = this.strategy.analyze(
            PhaseType.HOLDING_PATTERN,
            false,
            20.0D,
            3,
            true,
            true,
            true
        );

        assertFalse(plan.landingWindow());
        assertTrue(plan.prioritizeCrystals());
        assertEquals("sword", plan.preferredWeapon());
        assertEquals("combat:dragon:crystal_priority", plan.summaryCode());
    }

    @Test
    void treatsLandingPhaseAsCloseRangeAttackWindow() {
        EnderDragonStrategy.DragonTacticalPlan plan = this.strategy.analyze(
            PhaseType.LANDING,
            true,
            12.0D,
            0,
            true,
            true,
            true
        );

        assertTrue(plan.landingWindow());
        assertTrue(plan.closeForMelee());
        assertFalse(plan.prioritizeCrystals());
        assertEquals(EnderDragonStrategy.LANDING_MELEE_DISTANCE, plan.preferredDistance(), 1.0E-6D);
        assertEquals("combat:dragon:landing_attack", plan.summaryCode());
    }

    @Test
    void movementTargetLocksOntoCrystalBeforeDragon() {
        EnderDragonStrategy.DragonTacticalPlan plan = this.strategy.analyze(
            PhaseType.STRAFE_PLAYER,
            false,
            18.0D,
            1,
            true,
            true,
            true
        );

        Vec3d target = this.strategy.chooseMovementTarget(
            new Vec3d(0.0D, 64.0D, 0.0D),
            new Vec3d(20.0D, 80.0D, 20.0D),
            new Vec3d(5.0D, 70.0D, 5.0D),
            plan
        );

        assertEquals(new Vec3d(5.0D, 70.0D, 5.0D), target);
    }

    @Test
    void flightTrackingKeepsStandoffDistance() {
        EnderDragonStrategy.DragonTacticalPlan plan = this.strategy.analyze(
            PhaseType.HOLDING_PATTERN,
            false,
            20.0D,
            0,
            true,
            true,
            false
        );

        Vec3d target = this.strategy.chooseMovementTarget(
            new Vec3d(0.0D, 64.0D, 0.0D),
            new Vec3d(20.0D, 80.0D, 0.0D),
            null,
            plan
        );

        assertEquals(8.0D, target.x, 1.0E-6D);
        assertEquals(64.0D, target.y, 1.0E-6D);
        assertEquals(0.0D, target.z, 1.0E-6D);
        assertTrue(plan.trackFlight());
    }
}
