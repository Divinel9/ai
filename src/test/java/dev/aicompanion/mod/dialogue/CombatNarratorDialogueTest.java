package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class CombatNarratorDialogueTest {
    @Test
    void focusesOnFinishAtLowEnemyHealth() {
        CombatNarratorDialogue dialogue = new CombatNarratorDialogue();
        CombatNarratorDialogue.NarrationLine line = dialogue.narrate(
            "zombie",
            CombatDialogue.CombatPhase.MID,
            0.2D,
            false,
            SocialStyle.ADAPTIVE
        );
        assertEquals("finish", line.focus());
    }
}
