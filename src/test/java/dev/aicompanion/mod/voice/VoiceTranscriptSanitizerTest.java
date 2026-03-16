package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceTranscriptSanitizerTest {
    @Test
    void trimsTranscriptAndDefaultsLocale() {
        SpeechInput input = new SpeechInput("  동료야 나무 좀 모아와  ", "", 1.5D);

        SpeechInput sanitized = VoiceTranscriptSanitizer.sanitize(input).orElseThrow();

        assertEquals("동료야 나무 좀 모아와", sanitized.transcript());
        assertEquals("ko-KR", sanitized.locale());
        assertEquals(1.0D, sanitized.confidence());
    }

    @Test
    void rejectsBlankTranscript() {
        assertTrue(VoiceTranscriptSanitizer.sanitize(new SpeechInput("   ", "ko-KR", 0.4D)).isEmpty());
    }
}
