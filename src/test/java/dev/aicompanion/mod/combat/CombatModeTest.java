package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatModeTest {
    @Test
    void highHealthIsAggressive() {
        assertEquals(CombatMode.AGGRESSIVE, CombatController.resolveCurrentCombatMode(0.70F));
    }

    @Test
    void midHealthIsBalanced() {
        assertEquals(CombatMode.BALANCED, CombatController.resolveCurrentCombatMode(0.50F));
    }

    @Test
    void lowHealthIsDefensive() {
        assertEquals(CombatMode.DEFENSIVE, CombatController.resolveCurrentCombatMode(0.25F));
    }

    @Test
    void exactlyAtAggressiveThresholdIsBalanced() {
        assertEquals(CombatMode.BALANCED, CombatController.resolveCurrentCombatMode(0.60F));
    }

    @Test
    void exactlyAtDefensiveThreshold() {
        assertEquals(CombatMode.DEFENSIVE, CombatController.resolveCurrentCombatMode(0.30F));
    }

    @Test
    void fullHealthIsAggressive() {
        assertEquals(CombatMode.AGGRESSIVE, CombatController.resolveCurrentCombatMode(1.0F));
    }

    @Test
    void criticalHealthIsDefensive() {
        assertEquals(CombatMode.DEFENSIVE, CombatController.resolveCurrentCombatMode(0.01F));
    }

    @Test
    void defensiveModeBoostsRangedEnemyScore() {
        assertEquals(40.0D, CombatController.combatModeRangedBonusForTest(CombatMode.DEFENSIVE, "skeleton"));
        assertEquals(40.0D, CombatController.combatModeRangedBonusForTest(CombatMode.DEFENSIVE, "witch"));
    }

    @Test
    void aggressiveModeNoRangedBoost() {
        assertEquals(0.0D, CombatController.combatModeRangedBonusForTest(CombatMode.AGGRESSIVE, "skeleton"));
    }

    @Test
    void modeTransitionDetected() {
        CombatMode previous = CombatController.resolveCurrentCombatMode(0.70F);
        CombatMode next = CombatController.resolveCurrentCombatMode(0.25F);
        assertTrue(CombatController.didCombatModeChangeForTest(previous, next));
    }

    @Test
    void noTransitionWhenModeUnchanged() {
        CombatMode previous = CombatController.resolveCurrentCombatMode(0.45F);
        CombatMode next = CombatController.resolveCurrentCombatMode(0.50F);
        assertFalse(CombatController.didCombatModeChangeForTest(previous, next));
    }

    @Test
    void computeMostFrequentEnemyStillWorks() {
        assertEquals("zombie", CombatController.computeMostFrequentEnemy(
            java.util.List.of("zombie", "zombie", "creeper")));
    }

    @Test
    void aggressiveModeSkipsKiting() {
        assertFalse(CombatController.shouldEnterKitingModeForModeTest(
            CombatMode.AGGRESSIVE,
            "skeleton",
            5.0D,
            true
        ));
    }

    @Test
    void defensiveModeRaisesAutoRetreatThreshold() {
        assertTrue(CombatController.shouldAutoRetreatForModeTest(8.0F, 20.0F, CombatMode.DEFENSIVE));
        assertFalse(CombatController.shouldAutoRetreatForModeTest(8.0F, 20.0F, CombatMode.BALANCED));
    }

    @Test
    void aggressiveModeCanReengageImmediatelyInsideAttackReach() {
        assertTrue(CombatController.shouldAttemptCloseRangeReengageForModeTest(
            CombatMode.AGGRESSIVE,
            3.0D,
            true,
            0L
        ));
        assertFalse(CombatController.shouldAttemptCloseRangeReengageForModeTest(
            CombatMode.BALANCED,
            3.0D,
            true,
            0L
        ));
    }

    @Test
    void multiTargetPlanUsesFlankingApproachOutsideAttackReach() {
        assertTrue(CombatController.shouldUseFlankingApproachForTest("multi_target", "focus_fire", 6.0D));
        assertTrue(CombatController.shouldUseFlankingApproachForTest("duel", "funnel", 6.0D));
    }

    @Test
    void closeRangeDoesNotUseFlankingApproach() {
        assertFalse(CombatController.shouldUseFlankingApproachForTest("multi_target", "focus_fire", 2.5D));
        assertFalse(CombatController.shouldUseFlankingApproachForTest("duel", "single_target", 6.0D));
    }
}
