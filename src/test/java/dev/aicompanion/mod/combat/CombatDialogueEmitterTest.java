package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatDialogueEmitterTest {
    @Test void emitsEngageCode() { assertEquals("combat:dialogue:engage:zombie", new CombatDialogueEmitter().emitEngageCode("zombie")); }
    @Test void suppressesDuplicateTarget() { CombatDialogueEmitter e = new CombatDialogueEmitter(); e.emitEngageCode("zombie"); assertFalse(e.shouldEmit("zombie")); }
    @Test void allowsNewTarget() { CombatDialogueEmitter e = new CombatDialogueEmitter(); e.emitEngageCode("zombie"); assertTrue(e.shouldEmit("skeleton")); }
}
