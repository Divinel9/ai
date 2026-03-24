package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class SttConfidenceFilterTest {
    @Test
    void keepsTranscriptWhenConfidenceExceedsThreshold() {
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(
            new SpeechInput("동료야 가줘", "ko-KR", 0.85D),
            config(0.60D)
        );

        assertTrue(sanitized.isPresent());
        assertEquals("동료야 가줘", sanitized.orElseThrow().transcript());
    }

    @Test
    void dropsTranscriptWhenConfidenceIsTooLow() {
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(
            new SpeechInput("동료야 가줘", "ko-KR", 0.40D),
            config(0.60D)
        );

        assertTrue(sanitized.isEmpty());
    }

    @Test
    void keepsLegacyTranscriptWhenConfidenceIsUnset() {
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(
            new SpeechInput("동료야 가줘", "ko-KR", 0.0D),
            config(0.60D)
        );

        assertTrue(sanitized.isPresent());
    }

    private VoiceRuntimeConfig config(double minConfidence) {
        return new VoiceRuntimeConfig(
            Optional.empty(),
            "test",
            "https://example.invalid",
            "stt",
            "ko",
            minConfidence,
            "tts",
            "voice",
            "pcm",
            1.0D,
            -40.0D,
            2,
            0L,
            5,
            30_000L,
            Duration.ofSeconds(1),
            Duration.ofSeconds(1),
            8_000L,
            6.0D
        );
    }
}
