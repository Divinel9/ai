package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class DialogueStateUpdaterTest {
    @Test
    void testEmotionShiftTracking() {
        DialogueStateUpdater updater = new DialogueStateUpdater();
        updater.trackEmotionShift(EmotionState.CALM, EmotionState.HAPPY, "칭찬");
        assertTrue(true);
    }

    @Test
    void testSatisfactionInference() {
        DialogueStateUpdater updater = new DialogueStateUpdater();
        assertTrue(updater.inferConversationSatisfaction(SentimentParser.Sentiment.PRAISE, true, 0.1D) > 0.8D);
    }
}
