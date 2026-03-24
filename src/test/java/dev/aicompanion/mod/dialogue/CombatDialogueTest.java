package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatDialogueTest {
    @Test void testCombatLines() {
        CombatDialogue dialogue = new CombatDialogue();
        assertTrue(dialogue.getCombatLine(CombatDialogue.CombatPhase.START, 0).contains("start"));
        assertTrue(dialogue.getCombatLine(CombatDialogue.CombatPhase.MID, 0).contains("mid"));
        assertTrue(dialogue.getCombatLine(CombatDialogue.CombatPhase.END, 0).contains("end"));
    }
}
