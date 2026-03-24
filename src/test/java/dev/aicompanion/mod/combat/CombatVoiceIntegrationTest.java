package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatVoiceIntegrationTest {
    @Test
    void creeperDetectionUsesAlertStatus() {
        assertEquals("voice:alert:creeper", CombatController.combatVoiceStatusForTest(true, true, false, "brave"));
    }

    @Test
    void combatStartUsesPersonalitySpecificVoiceStatus() {
        String status = CombatController.combatVoiceStatusForTest(false, true, false, "loyal");

        assertTrue(status.startsWith("combat:voice="));
        assertEquals("combat:voice=protective_engage", status);
    }

    @Test
    void combatVictoryUsesVictoryVoiceStatus() {
        assertEquals("combat:voice=target_cleared", CombatController.combatVoiceStatusForTest(false, false, true, "curious"));
    }

    @Test
    void retreatUsesRetreatVoiceStatus() {
        assertEquals("combat:voice=wise_retreat", CombatController.combatVoiceStatusForTest(false, false, false, "cautious"));
    }

    @Test
    void combatModeTransitionEmitsStatusCode() {
        assertEquals("combat:mode_change:DEFENSIVE", CombatController.combatModeTransitionCodeForTest(CombatMode.AGGRESSIVE, CombatMode.DEFENSIVE));
    }

    @Test
    void engageDialogueUsesTargetTypeCode() {
        assertEquals("combat:dialogue:engage:creeper", CombatController.combatEngageDialogueForTest("creeper"));
    }

    @Test
    void criticalDangerForcesRetreatDecision() {
        assertTrue(CombatController.shouldForceRetreatForCriticalDangerForTest(0.08F, false));
        assertTrue(CombatController.shouldForceRetreatForCriticalDangerForTest(0.40F, true));
    }

    @Test
    void progressReporterEmitsHalfAndAlmostCodes() {
        assertEquals("combat:progress:half_defeated", CombatController.combatProgressCodeForTest(0.40F, 80L));
        assertEquals("combat:progress:almost_defeated", CombatController.combatProgressCodeForTest(0.10F, 80L));
    }

    @Test
    void victoryAndDefeatHelpersReturnStatusCodes() {
        assertTrue(CombatController.combatVictoryCodeForTest(1L).startsWith("combat:dialogue:victory:variant_"));
        assertEquals("combat:dialogue:defeat:low_health", CombatController.combatDefeatCodeForTest("low_health"));
    }

    @Test
    void masteryLevelUpCodeMatchesEmitterFormat() {
        assertEquals(
            "confidence:mastery_level_up=combat:skilled",
            CombatController.masteryLevelUpCodeForTest("combat", dev.aicompanion.mod.ai.confidence.MasteryTracker.MasteryLevel.SKILLED)
        );
    }
}
