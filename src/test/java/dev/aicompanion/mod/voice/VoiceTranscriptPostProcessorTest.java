package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import org.junit.jupiter.api.Test;

final class VoiceTranscriptPostProcessorTest {
    @Test
    void deduplicatesConsecutiveWords() {
        assertEquals("가줘", VoiceTranscriptPostProcessor.deduplicateConsecutive("가줘 가줘 가줘"));
    }

    @Test
    void keepsSentenceWithoutConsecutiveDuplicates() {
        assertEquals("동료야 나무 좀 모아와", VoiceTranscriptPostProcessor.deduplicateConsecutive("동료야 나무 좀 모아와"));
    }

    @Test
    void removesFillerPhrasesAndKeepsMeaningfulWords() {
        assertEquals("나무 좀 캐줘", VoiceTranscriptPostProcessor.removeFillers("음 나무 좀 캐줘", RegistryLexicon.getFillerPhrases()));
    }
}
