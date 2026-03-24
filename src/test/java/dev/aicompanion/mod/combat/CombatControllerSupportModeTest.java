package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

final class CombatControllerSupportModeTest {
    @Test
    void protectPlayerModeRequiresCombatDirectiveAndProtectRationale() {
        assertTrue(CombatController.isProtectPlayerModeForTest("", "heuristic-protect", CompanionDirective.COMBAT_SUPPORT));
        assertFalse(CombatController.isProtectPlayerModeForTest("zombie", "heuristic-protect", CompanionDirective.COMBAT_SUPPORT));
        assertFalse(CombatController.isProtectPlayerModeForTest("", "heuristic-chat", CompanionDirective.COMBAT_SUPPORT));
        assertFalse(CombatController.isProtectPlayerModeForTest("", "heuristic-protect", CompanionDirective.OBSERVE_WORLD));
    }

    @Test
    void protectPlayerRangeStaysInsideNearbyTargetWindow() {
        assertTrue(CombatController.isProtectPlayerCandidateForTest(11.9D, true));
        assertTrue(CombatController.isProtectPlayerCandidateForTest(12.0D, true));
        assertFalse(CombatController.isProtectPlayerCandidateForTest(12.1D, true));
        assertFalse(CombatController.isProtectPlayerCandidateForTest(8.0D, false));
    }

    @Test
    void stopCombatOnlyTriggersForCombatSupportSubaction() {
        assertTrue(CombatController.shouldStopCombatForTest("stop_combat", CompanionDirective.COMBAT_SUPPORT));
        assertFalse(CombatController.shouldStopCombatForTest("attack_entity", CompanionDirective.COMBAT_SUPPORT));
        assertFalse(CombatController.shouldStopCombatForTest("stop_combat", CompanionDirective.OBSERVE_WORLD));
    }

    @Test
    void stopCombatSwitchesDirectiveToObserveWorld() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        settings.setRequestedCombatTarget("zombie");

        CombatController.applyStopCombatDirectiveForTest(settings);

        assertTrue(settings.getRequestedCombatTarget().isBlank());
        assertTrue(settings.getCurrentDirective() == CompanionDirective.OBSERVE_WORLD);
        assertTrue(settings.getLastWorkCycleSummary().equals("combat:stopped"));
    }

    @Test
    void lootAfterCombatRunsOnlyWhenAreaIsSafe() {
        assertTrue(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.COMBAT_SUPPORT, 0, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(false, CompanionDirective.COMBAT_SUPPORT, 0, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.OBSERVE_WORLD, 0, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.COMBAT_SUPPORT, 1, false));
        assertFalse(CombatController.shouldHandlePendingLootAfterCombatForTest(true, CompanionDirective.COMBAT_SUPPORT, 0, true));
    }

    @Test
    void lootAfterCombatPicksUpWhenInsideReach() {
        assertTrue(CombatController.shouldPickUpLootNowForTest(4.0D));
        assertTrue(CombatController.shouldPickUpLootNowForTest(1.0D));
        assertFalse(CombatController.shouldPickUpLootNowForTest(4.01D));
    }

    @Test
    void targetPriorityAddsStrongWeightToMatchingThreats() {
        assertTrue(CombatController.priorityBonusForTest("creeper", "creeper", "") >= 36.0D);
        assertTrue(CombatController.priorityBonusForTest("skeleton", "", "ranged") >= 16.0D);
        assertEquals(0.0D, CombatController.priorityBonusForTest("zombie", "creeper", ""));
    }

    @Test
    void defensiveStyleRetreatsEarlierThanAggressiveStyle() {
        assertTrue(CombatController.shouldRetreatForTest(0.39F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.DEFENSIVE));
        assertFalse(CombatController.shouldRetreatForTest(0.39F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.AGGRESSIVE));
    }

    @Test
    void lootCompletionSummaryReflectsCollectedSweep() {
        assertEquals("Recovered nearby combat drops", CombatController.buildLootCompletionSummaryForTest(0, 0));
        assertEquals(
            "Recovered 3 combat drops across 2 item types",
            CombatController.buildLootCompletionSummaryForTest(3, 2)
        );
    }
}
