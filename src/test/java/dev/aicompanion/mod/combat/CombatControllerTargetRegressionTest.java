package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.ZombieEntity;
import org.junit.jupiter.api.Test;

final class CombatControllerTargetRegressionTest {
    @Test
    void treatsSlimeAsCombatThreatType() {
        assertTrue(CombatController.isCombatThreatClassForTest(SlimeEntity.class));
        assertTrue(CombatController.isCombatThreatClassForTest(ZombieEntity.class));
    }

    @Test
    void matchesSpecificRequestedHostileType() {
        assertTrue(CombatController.requestedTargetMatchesHostileTypeForTest("slime", "slime"));
        assertTrue(CombatController.requestedTargetMatchesHostileTypeForTest("small_slime", "slime"));
        assertTrue(CombatController.requestedTargetMatchesHostileTypeForTest("creeper", "크리퍼"));
        assertTrue(CombatController.requestedTargetMatchesHostileTypeForTest("skeleton", "해골"));
        assertFalse(CombatController.requestedTargetMatchesHostileTypeForTest("zombie", "slime"));
    }

    @Test
    void keepsGenericHostileTargetBroad() {
        assertTrue(CombatController.requestedTargetMatchesHostileTypeForTest("zombie", "hostile"));
        assertTrue(CombatController.requestedTargetMatchesHostileTypeForTest("slime", ""));
    }

    @Test
    void derivesCombatSpecificOutcomeKinds() {
        assertTrue(CombatController.combatOutcomeKind("kill", "Won a nearby combat engagement").equals("target_eliminated"));
        assertTrue(CombatController.combatOutcomeKind("retreat", "Disengaged from combat").equals("retreated_pressure"));
        assertTrue(CombatController.combatOutcomeKind("abort", "Could not reach combat target skeleton").equals("target_unreachable"));
        assertTrue(CombatController.combatOutcomeKind("abort", "No nearby hostile remained for combat support").equals("no_target_remaining"));
    }

    @Test
    void abortThresholdsRequireRepeatedRuntimeFailure() {
        assertFalse(CombatController.shouldAbortForMissingTarget(19));
        assertTrue(CombatController.shouldAbortForMissingTarget(20));
        assertFalse(CombatController.shouldAbortForLostPursuit(59));
        assertTrue(CombatController.shouldAbortForLostPursuit(60));
        assertFalse(CombatController.shouldAbortForUnreachableTarget(29));
        assertTrue(CombatController.shouldAbortForUnreachableTarget(30));
    }

    @Test
    void continuesExplicitPursuitForMatchingNearbyTarget() {
        assertTrue(CombatController.shouldContinueExplicitPursuitForTest("slime", "slime", 13.5D, 9.0D));
        assertTrue(CombatController.shouldContinueExplicitPursuitForTest("zombie", "hostile", 18.0D, 20.0D));
        assertFalse(CombatController.shouldContinueExplicitPursuitForTest("zombie", "slime", 8.0D, 8.0D));
        assertFalse(CombatController.shouldContinueExplicitPursuitForTest("slime", "slime", 25.0D, 26.0D));
    }

    @Test
    void keepsNearbyOnlyCombatRequestsInsideScanRange() {
        assertTrue(CombatController.shouldContinueExplicitPursuitForTest("creeper", "creeper", true, 10.0D, 11.5D));
        assertFalse(CombatController.shouldContinueExplicitPursuitForTest("creeper", "creeper", true, 13.0D, 12.5D));
    }

    @Test
    void attemptsCloseRangeReengageOnlyWhenVisibleAndOffCooldown() {
        assertTrue(CombatController.shouldAttemptCloseRangeReengageForTest(3.0D, true, 12L));
        assertTrue(CombatController.shouldAttemptCloseRangeReengageForTest(4.2D, true, 20L));
        assertFalse(CombatController.shouldAttemptCloseRangeReengageForTest(4.5D, true, 20L));
        assertFalse(CombatController.shouldAttemptCloseRangeReengageForTest(3.0D, false, 20L));
        assertFalse(CombatController.shouldAttemptCloseRangeReengageForTest(3.0D, true, 11L));
    }

    @Test
    void attemptsCloseRangeRepositionOnlyForShortObstructions() {
        assertTrue(CombatController.shouldAttemptCloseRangeRepositionForTest(4.8D, false, 4, 10L));
        assertFalse(CombatController.shouldAttemptCloseRangeRepositionForTest(5.5D, false, 4, 10L));
        assertFalse(CombatController.shouldAttemptCloseRangeRepositionForTest(4.8D, true, 4, 10L));
        assertFalse(CombatController.shouldAttemptCloseRangeRepositionForTest(4.8D, false, 3, 10L));
        assertFalse(CombatController.shouldAttemptCloseRangeRepositionForTest(4.8D, false, 4, 9L));
    }

    @Test
    void attemptsVerticalRepositionOnlyForNearbyLedgeTargets() {
        assertTrue(CombatController.shouldAttemptVerticalRepositionForTest(5.5D, false, 1.2D, 4, 10L));
        assertTrue(CombatController.shouldAttemptVerticalRepositionForTest(5.0D, false, -1.1D, 4, 12L));
        assertFalse(CombatController.shouldAttemptVerticalRepositionForTest(6.2D, false, 1.2D, 4, 10L));
        assertFalse(CombatController.shouldAttemptVerticalRepositionForTest(5.5D, true, 1.2D, 4, 10L));
        assertFalse(CombatController.shouldAttemptVerticalRepositionForTest(5.5D, false, 0.4D, 4, 10L));
        assertFalse(CombatController.shouldAttemptVerticalRepositionForTest(5.5D, false, 3.0D, 4, 10L));
        assertFalse(CombatController.shouldAttemptVerticalRepositionForTest(5.5D, false, 1.2D, 3, 10L));
    }

    @Test
    void usesThreatAwareSpacingForCreepersAndRangedHostiles() {
        assertTrue(CombatController.shouldAttemptThreatAwareSpacingForTest("creeper", 4.0D, true));
        assertTrue(CombatController.shouldAttemptThreatAwareSpacingForTest("skeleton", 3.2D, true));
        assertTrue(CombatController.shouldAttemptThreatAwareSpacingForTest("witch", 3.4D, true));
        assertFalse(CombatController.shouldAttemptThreatAwareSpacingForTest("zombie", 3.2D, true));
        assertFalse(CombatController.shouldAttemptThreatAwareSpacingForTest("creeper", 5.0D, false));
        assertTrue(CombatController.desiredEngagementDistanceForTest("creeper") > CombatController.desiredEngagementDistanceForTest("zombie"));
        assertTrue(CombatController.desiredEngagementDistanceForTest("skeleton") > CombatController.desiredEngagementDistanceForTest("zombie"));
    }

    @Test
    void adjustsThreatAwareSpacingForShieldAndFragileOwner() {
        double creeperBase = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false);
        double creeperShield = CombatController.desiredEngagementDistanceForContextTest("creeper", true, false);
        double creeperFragileOwner = CombatController.desiredEngagementDistanceForContextTest("creeper", false, true);
        double skeletonBase = CombatController.desiredEngagementDistanceForContextTest("skeleton", false, false);
        double skeletonShield = CombatController.desiredEngagementDistanceForContextTest("skeleton", true, false);
        double skeletonFragileOwner = CombatController.desiredEngagementDistanceForContextTest("skeleton", false, true);

        assertTrue(creeperShield < creeperBase);
        assertTrue(creeperFragileOwner > creeperBase);
        assertTrue(skeletonShield < skeletonBase);
        assertTrue(skeletonFragileOwner > skeletonBase);
        assertTrue(CombatController.desiredEngagementDistanceForContextTest("zombie", true, true) >= CombatController.desiredEngagementDistanceForTest("zombie"));
    }

    @Test
    void separatesSwingFailurePressureFromNavigationPressure() {
        double creeperBase = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, false, false);
        double creeperNavigationPressure = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, false, true);
        double creeperSwingFailure = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, true, false);
        double skeletonBase = CombatController.desiredEngagementDistanceForContextTest("skeleton", false, false, false, false);
        double skeletonNavigationPressure = CombatController.desiredEngagementDistanceForContextTest("skeleton", false, false, false, true);
        double skeletonSwingFailure = CombatController.desiredEngagementDistanceForContextTest("skeleton", false, false, true, false);

        assertTrue(creeperNavigationPressure > creeperBase);
        assertTrue(creeperSwingFailure > creeperNavigationPressure);
        assertTrue(skeletonNavigationPressure > skeletonBase);
        assertTrue(skeletonSwingFailure > skeletonNavigationPressure);
        assertTrue(CombatController.desiredEngagementDistanceForContextTest("zombie", false, false, false, true) >= CombatController.desiredEngagementDistanceForTest("zombie"));
    }

    @Test
    void verifiedHitClearsStalePressureMoreAggressively() {
        double creeperNavigationPressure = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, false, true, false);
        double creeperSwingFailure = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, true, false, false);
        double creeperRecovered = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, true, true, true);
        double skeletonRecovered = CombatController.desiredEngagementDistanceForContextTest("skeleton", false, false, true, true, true);

        assertTrue(creeperRecovered < creeperNavigationPressure || creeperRecovered < creeperSwingFailure);
        assertTrue(skeletonRecovered <= CombatController.desiredEngagementDistanceForContextTest("skeleton", false, false, true, false, false));
        assertTrue(creeperRecovered >= CombatController.desiredEngagementDistanceForTest("creeper"));
    }

    @Test
    void verifiedHitDecayDiffersByHostileType() {
        double creeperShortRecovery = CombatController.desiredEngagementDistanceForRecoveryAgeTest("creeper", false, false, true, true, 18);
        double skeletonShortRecovery = CombatController.desiredEngagementDistanceForRecoveryAgeTest("skeleton", false, false, true, true, 18);
        double skeletonBase = CombatController.desiredEngagementDistanceForTest("skeleton");
        double creeperPressured = CombatController.desiredEngagementDistanceForContextTest("creeper", false, false, true, true, false);

        assertTrue(skeletonShortRecovery <= skeletonBase + 0.01D);
        assertTrue(creeperShortRecovery > CombatController.desiredEngagementDistanceForTest("creeper"));
        assertTrue(creeperShortRecovery >= skeletonShortRecovery);
        assertTrue(creeperShortRecovery <= creeperPressured);
    }
}
