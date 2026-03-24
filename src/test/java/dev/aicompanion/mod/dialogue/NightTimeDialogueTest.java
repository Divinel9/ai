package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class NightTimeDialogueTest {
    @Test
    void buildsThreatFocusedNightReport() {
        NightTimeDialogue dialogue = new NightTimeDialogue();
        NightTimeDialogue.NightReport report = dialogue.generateNightReport(
            40L,
            EmotionState.ALERT,
            SocialStyle.ADAPTIVE,
            true,
            false
        );
        assertEquals("threat", report.focus());
        assertTrue(report.caution());
    }
}
