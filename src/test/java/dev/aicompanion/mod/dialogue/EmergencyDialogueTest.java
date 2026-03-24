package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class EmergencyDialogueTest {
    @Test
    void composesHighSeverityCreeperAlert() {
        EmergencyDialogue dialogue = new EmergencyDialogue();
        EmergencyDialogue.AlertLine line = dialogue.composeAlert(
            EmergencyDialogue.EmergencyType.CREEPER,
            0.8F,
            SocialStyle.ADAPTIVE
        );
        assertEquals(5, line.severity());
        assertTrue(line.shouldInterrupt());
    }
}
