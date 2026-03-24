package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

final class CombatPhase9Test {
    @Test
    void hostileDiscovery_unreachableTargetDisengagesWithTruthfulOutcome() {
        assertTrue(CombatController.shouldAbortForUnreachableTarget(30));
        assertEquals(
            "target_unreachable",
            CombatController.combatOutcomeKind("abort", "Could not reach combat target Zombie")
        );
    }

    @Test
    void hostileKill_lootSweep_completionReturnsToObserveWorld() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        settings.setRequestedCombatTarget("zombie");

        CombatController.applyFinishedCombatDirectiveForTest(settings);

        assertEquals(CompanionDirective.OBSERVE_WORLD, settings.getCurrentDirective());
        assertEquals("combat:loot-complete", settings.getLastWorkCycleSummary());
        assertTrue(settings.getRequestedCombatTarget().isBlank());
    }

    @Test
    void protectPlayer_thenStopCombat_returnsObserveWorld() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        settings.setRequestedCombatTarget("hostile");

        CombatController.applyStopCombatDirectiveForTest(settings);

        assertEquals(CompanionDirective.OBSERVE_WORLD, settings.getCurrentDirective());
        assertEquals("combat:stopped", settings.getLastWorkCycleSummary());
        assertTrue(settings.getRequestedCombatTarget().isBlank());
    }
}
