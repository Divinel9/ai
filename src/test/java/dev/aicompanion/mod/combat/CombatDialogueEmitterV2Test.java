package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatDialogueEmitterV2Test {
    @Test
    void testBattleCryEmission() {
        assertTrue(new CombatDialogueEmitter().emitBattleCry("zombie", 3).contains("combat.battle_cry"));
    }

    @Test
    void testPainReaction() {
        assertEquals("combat.pain_heavy", new CombatDialogueEmitter().emitPainReaction(0.3D, 0.8D));
    }

    @Test
    void testCloseCallReaction() {
        assertEquals("combat.close_call", new CombatDialogueEmitter().emitCloseCallReaction(0.05D));
    }

    @Test
    void testFearEscalation() {
        assertEquals("combat.fear_3", new CombatDialogueEmitter().emitFearEscalation(0.04D, 0));
    }

    @Test
    void testDodgeAttemptEmission() {
        assertEquals("combat.dodge_success", new CombatDialogueEmitter().emitDodgeAttempt(true));
    }

    @Test
    void testCriticalHitReaction() {
        assertTrue(new CombatDialogueEmitter().emitCriticalHitReaction(true, 8.0D).contains("combat.crit_deal"));
    }

    @Test
    void testFriendlyFireReaction() {
        assertTrue(new CombatDialogueEmitter().emitFriendlyFireReaction("player", 5.0D).contains("combat.friendly_fire"));
    }

    @Test
    void testHealthPotionAnnouncement() {
        assertEquals("combat.potion_use", new CombatDialogueEmitter().emitHealthPotionUse(4.0D, 8.0D));
    }

    @Test
    void testTargetSwitchEmission() {
        assertTrue(new CombatDialogueEmitter().emitTargetSwitch("zombie", "skeleton").contains("combat.target_switch"));
    }

    @Test
    void testRetreatAnnouncement() {
        assertEquals("combat.retreat_low_hp", new CombatDialogueEmitter().emitRetreatAnnouncement("low_hp"));
    }

    @Test
    void testRallyCallEmission() {
        assertTrue(new CombatDialogueEmitter().emitRallyCall(2).contains("combat.rally"));
    }

    @Test
    void testThreatAssessment() {
        assertEquals("combat.threat_extreme", new CombatDialogueEmitter().emitThreatAssessment(3, true, 0.2D));
    }

    @Test
    void testCombatTipEmission() {
        assertEquals("combat.tip_creeper", new CombatDialogueEmitter().emitCombatTip("creeper"));
    }

    @Test
    void testDamageAccumulationWarning() {
        assertEquals("combat.damage_warning", new CombatDialogueEmitter().emitDamageAccumulationWarning(10.0D, 20.0D));
    }

    @Test
    void testWeaknessDiscoveryEmission() {
        assertTrue(new CombatDialogueEmitter().emitWeaknessDiscovery("blaze", "weakness.water").contains("combat.weakness_found"));
    }

    @Test
    void testEnvironmentWarning() {
        assertEquals("combat.env_lava", new CombatDialogueEmitter().emitEnvironmentWarning("lava"));
    }

    @Test
    void testEncouragementEmission() {
        assertEquals("combat.encourage_kill", new CombatDialogueEmitter().emitEncouragement(0.8D, 4));
    }

    @Test
    void testCombatExpressionsTick() {
        CombatDialogueEmitter emitter = new CombatDialogueEmitter();
        emitter.emitEngageCode("zombie");
        assertTrue(emitter.tickCombatExpressions(null, 5L).contains("combat.battle_cry"));
    }
}
