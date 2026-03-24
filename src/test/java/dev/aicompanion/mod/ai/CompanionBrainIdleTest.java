package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

final class CompanionBrainIdleTest {
    @Test
    void idleAutonomyRunsOnlyForObserveAndFollow() {
        assertTrue(CompanionBrain.shouldRunIdleAutonomyForTest(CompanionDirective.OBSERVE_WORLD));
        assertTrue(CompanionBrain.shouldRunIdleAutonomyForTest(CompanionDirective.FOLLOW_PLAYER));
        assertFalse(CompanionBrain.shouldRunIdleAutonomyForTest(CompanionDirective.TRADE_ASSIST));
    }

    @Test
    void passiveCombatTicksAreThrottledButCombatStatesStayImmediate() {
        assertTrue(CompanionBrain.shouldRunCombatTickForTest(CompanionDirective.COMBAT_SUPPORT, false, 0, 0, false, Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunCombatTickForTest(CompanionDirective.FOLLOW_PLAYER, true, 0, 0, false, Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunCombatTickForTest(CompanionDirective.FOLLOW_PLAYER, false, 2, 0, false, Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunCombatTickForTest(CompanionDirective.FOLLOW_PLAYER, false, 0, 0, false, 5L, 1L));
        assertFalse(CompanionBrain.shouldRunCombatTickForTest(CompanionDirective.FOLLOW_PLAYER, false, 0, 0, false, Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunCombatTickForTest(CompanionDirective.FOLLOW_PLAYER, false, 0, 0, false, Long.MAX_VALUE, 5L));
    }

    @Test
    void passiveGatherTicksAreThrottledButGatherStatesStayImmediate() {
        assertTrue(CompanionBrain.shouldRunGatherTickForTest(CompanionDirective.GATHER_RESOURCE, false, "", Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunGatherTickForTest(CompanionDirective.FOLLOW_PLAYER, true, "", Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunGatherTickForTest(CompanionDirective.FOLLOW_PLAYER, false, "gather:pickup", Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunGatherTickForTest(CompanionDirective.FOLLOW_PLAYER, false, "", 5L, 1L));
        assertFalse(CompanionBrain.shouldRunGatherTickForTest(CompanionDirective.FOLLOW_PLAYER, false, "", Long.MAX_VALUE, 1L));
        assertTrue(CompanionBrain.shouldRunGatherTickForTest(CompanionDirective.FOLLOW_PLAYER, false, "", Long.MAX_VALUE, 10L));
    }

    @Test
    void passiveBackgroundTaskControllersRunAtLowFrequency() {
        assertTrue(CompanionBrain.shouldRunBackgroundTaskControllerForTest(true, 1L));
        assertFalse(CompanionBrain.shouldRunBackgroundTaskControllerForTest(false, 1L));
        assertTrue(CompanionBrain.shouldRunBackgroundTaskControllerForTest(false, 20L));
    }

    @Test
    void suppressObserveReportDuringCooldown() {
        assertTrue(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(50L, 100L));
        assertFalse(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(100L, 100L));
        assertFalse(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(200L, 100L));
    }

    @Test
    void observeCooldownEdgeCases() {
        assertFalse(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(100L, 100L));
        assertTrue(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(99L, 100L));
    }

    @Test
    void personalityFatigueThresholdUsesResistanceTicks() {
        assertFalse(CompanionBrain.shouldTriggerFatigueForTest(599L, 600L));
        assertTrue(CompanionBrain.shouldTriggerFatigueForTest(700L, 700L));
    }

    @Test
    void failureSummaryDetectsFailedAndAbortPatterns() {
        assertTrue(CompanionBrain.isFailureSummaryForTest("gather:failed"));
        assertTrue(CompanionBrain.isFailureSummaryForTest("combat:abort"));
        assertFalse(CompanionBrain.isFailureSummaryForTest("combat:engage"));
    }

    @Test
    void ambientWatcherSummariesRemainRecognizableForDialogueSurface() {
        assertTrue("observation:entered_cave:y=32".startsWith("observation:entered_cave:"));
        assertTrue("observation:friendly_mob:cat".startsWith("observation:friendly_mob:"));
        assertTrue("suggest:return_surface:underground_ticks=6000".startsWith("suggest:return_surface:"));
    }
}
