package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class EmotionExpressiveDialogueTest {
    @Test
    void mapsEmotionToTone() {
        EmotionExpressiveDialogue dialogue = new EmotionExpressiveDialogue();
        EmotionExpressiveDialogue.ExpressiveLine line = dialogue.apply("status", EmotionState.EXCITED);
        assertEquals("bright", line.tone());
    }
}
