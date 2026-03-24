package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

/**
 * Phase 8: combat.single_hostile.approach_hit_abort.v1 검증,
 * disengage_truthful, loot sweep 완료 메시지 검증 테스트
 */
final class CombatPhase8Test {

    // --- [A] combat.single_hostile.approach_hit_abort.v1 ---

    @Test
    void combatSingleHostile_approachAndTarget_noTargetAbortThreshold() {
        // selectTarget이 null 반환할 때 noTargetTicks >= 20 이면 abort
        assertTrue(CombatController.shouldAbortForMissingTarget(20));
        assertFalse(CombatController.shouldAbortForMissingTarget(19));
    }

    @Test
    void combatSingleHostile_approachAndTarget_unreachableAbortThreshold() {
        // target이 ATTACK_REACH 초과이고 navigation path 없을 때
        // unreachableTicks >= 30 이면 abort
        assertTrue(CombatController.shouldAbortForUnreachableTarget(30));
        assertFalse(CombatController.shouldAbortForUnreachableTarget(29));
    }

    @Test
    void combatSingleHostile_approachAndTarget_pursuitContinuesWithinRange() {
        // COMBAT_SUPPORT 디렉티브에서 explicit pursuit — companion이 범위 내 있으면 계속 추적
        assertTrue(CombatController.shouldContinueExplicitPursuitForTest("zombie", "hostile", 10.0D, 8.0D));
        assertTrue(CombatController.shouldContinueExplicitPursuitForTest("creeper", "creeper", 11.0D, 9.0D));
    }

    @Test
    void combatSingleHostile_approachAndTarget_pursuitAbortsOutsideRange() {
        // 범위 초과시 pursuit 불가
        assertFalse(CombatController.shouldContinueExplicitPursuitForTest("zombie", "hostile", 25.0D, 26.0D));
    }

    @Test
    void combatSingleHostile_closeRangeReengage_triggersWhenVisibleAndOffCooldown() {
        // 가시 범위 내 + 쿨다운 지남 → close-range reengage (실제 공격 전 마지막 단계)
        assertTrue(CombatController.shouldAttemptCloseRangeReengageForTest(3.0D, true, 12L));
        assertTrue(CombatController.shouldAttemptCloseRangeReengageForTest(4.2D, true, 20L));
    }

    @Test
    void combatSingleHostile_closeRangeReengage_suppressedWhenCooldownActive() {
        assertFalse(CombatController.shouldAttemptCloseRangeReengageForTest(3.0D, true, 11L));
        assertFalse(CombatController.shouldAttemptCloseRangeReengageForTest(3.0D, false, 20L));
    }

    // --- [B] disengage_truthful ---

    @Test
    void disengageTruthful_lowHealthRetreatsAtDefensiveThreshold() {
        // aggression DEFENSIVE: healthRatio <= 0.4 → retreat
        assertTrue(CombatController.shouldRetreatForTest(0.39F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.DEFENSIVE));
        assertTrue(CombatController.shouldRetreatForTest(0.40F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.DEFENSIVE));
        assertFalse(CombatController.shouldRetreatForTest(0.41F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.DEFENSIVE));
    }

    @Test
    void disengageTruthful_aggressiveStyleHigherThreshold() {
        // aggression AGGRESSIVE: healthRatio <= 0.35 → retreat
        assertTrue(CombatController.shouldRetreatForTest(0.35F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.AGGRESSIVE));
        assertFalse(CombatController.shouldRetreatForTest(0.39F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.AGGRESSIVE));
    }

    @Test
    void disengageTruthful_crowdPressureTriggersRetreat() {
        // crowdPressure >= 14 → retreat
        assertTrue(CombatController.shouldRetreatForTest(0.8F, 2, 20.0F, 14.0D, 0.8D, AggressionLevel.BALANCED));
        assertFalse(CombatController.shouldRetreatForTest(0.8F, 2, 20.0F, 13.9D, 0.8D, AggressionLevel.BALANCED));
    }

    @Test
    void disengageTruthful_unreachableAbortTriggers() {
        // unreachableTicks >= 30 → abort (unreachable 조건)
        assertTrue(CombatController.shouldAbortForUnreachableTarget(30));
        assertFalse(CombatController.shouldAbortForUnreachableTarget(29));
    }

    // --- [C] loot sweep 완료 메시지 ---

    @Test
    void lootSweepComplete_summaryReflectsCollectedItems() {
        assertEquals("Recovered nearby combat drops", CombatController.buildLootCompletionSummaryForTest(0, 0));
        assertEquals("Recovered 1 combat drops across 1 item types", CombatController.buildLootCompletionSummaryForTest(1, 1));
        assertEquals("Recovered 5 combat drops across 3 item types", CombatController.buildLootCompletionSummaryForTest(5, 3));
    }

    @Test
    void lootSweepComplete_pendingLootRunsOnlyWhenSafe() {
        // 전투 완료 후 hostile 없을 때만 loot 처리
        assertTrue(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.COMBAT_SUPPORT, 0, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.COMBAT_SUPPORT, 1, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.COMBAT_SUPPORT, 0, true));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(false, CompanionDirective.COMBAT_SUPPORT, 0, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.OBSERVE_WORLD, 0, false));
    }

    @Test
    void lootSweepComplete_pickupTriggeredInsideReach() {
        assertTrue(CombatController.shouldPickUpLootNowForTest(4.0D));
        assertFalse(CombatController.shouldPickUpLootNowForTest(4.01D));
    }
}
