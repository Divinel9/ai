package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ProtectionDialogueEmitterTest {
    @Test void emitsWhenDefensiveNearPlayer() { assertTrue(new ProtectionDialogueEmitter().shouldEmitProtection(CombatMode.DEFENSIVE, 5.0D, true)); }
    @Test void notInAggressive() { assertFalse(new ProtectionDialogueEmitter().shouldEmitProtection(CombatMode.AGGRESSIVE, 5.0D, true)); }
    @Test void cooldownApplies() { ProtectionDialogueEmitter e = new ProtectionDialogueEmitter(); e.recordEmit(100L); assertTrue(e.isOnCooldown(150L)); }
}
