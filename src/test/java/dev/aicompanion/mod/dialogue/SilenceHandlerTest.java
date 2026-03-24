package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class SilenceHandlerTest {
    @Test
    void testUnpromptedSpeech() {
        assertTrue(new SilenceHandler().shouldSpeakUnprompted(1300L, EmotionState.CALM, 0.5D));
    }

    @Test
    void testSilenceBreakTopicSelection() {
        assertEquals("silence.story", new SilenceHandler().selectSilenceBreakTopic(EmotionState.CALM, "plains", true));
    }
}
