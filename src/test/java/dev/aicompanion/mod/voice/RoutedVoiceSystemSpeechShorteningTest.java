package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RoutedVoiceSystemSpeechShorteningTest {
    @Test
    void keepsShortSpeechUnchanged() {
        String text = "Okay. I am moving now.";

        assertEquals(text, RoutedVoiceSystem.shortenForSpeechForTest(text));
    }

    @Test
    void prefersSentenceBoundaryForLongSpeech() {
        String text = "First sentence stops here. Second sentence is much longer and should not be spoken because it adds too much delay for the in game voice path. Third sentence is unnecessary.";

        String shortened = RoutedVoiceSystem.shortenForSpeechForTest(text);

        assertTrue(shortened.endsWith("."));
        assertTrue(shortened.length() <= 96);
        assertEquals("First sentence stops here.", shortened);
    }

    @Test
    void usesTighterBudgetForLowLatencySpeech() {
        String text = "I found the target and I am moving in now with the sword ready for a fast attack near the player.";

        String shortened = RoutedVoiceSystem.shortenForSpeechForTest(text, true);

        assertTrue(shortened.length() <= 56);
        assertTrue(shortened.length() < text.length());
    }

    @Test
    void fallsBackToWhitespaceBoundaryWhenNoPunctuationExists() {
        String text = "this reply has no punctuation at all and it keeps going with many extra words so the speech path should shorten it on whitespace before it gets too long for text to speech playback in game";

        String shortened = RoutedVoiceSystem.shortenForSpeechForTest(text);

        assertTrue(shortened.length() <= 96);
        assertTrue(shortened.length() < text.length());
    }
}