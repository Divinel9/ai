package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceLanguageDetectorTest {
    @Test
    void detectsEnglishTranscript() {
        VoiceLanguageDetector detector = new VoiceLanguageDetector();
        VoiceLanguageDetector.LanguageMatch match = detector.detect("hello there");
        assertEquals("en", match.locale());
    }
}
