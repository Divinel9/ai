package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class VoiceRuntimeConfigSttConfidenceTest {
    @Test void defaultConfidenceValuePresent() { assertEquals(0.60D, sample().withSttMinConfidence(0.60D).sttMinConfidence()); }
    @Test void withSttMinConfidenceUpdatesValue() { assertEquals(0.80D, sample().withSttMinConfidence(0.80D).sttMinConfidence()); }
    @Test void withSttMinConfidenceKeepsTtsModel() { assertEquals(sample().ttsModel(), sample().withSttMinConfidence(0.8D).ttsModel()); }

    private static VoiceRuntimeConfig sample() {
        return new VoiceRuntimeConfig(Optional.empty(), "none", "base", "stt", "ko", 0.60D, "tts", "voice", "pcm", 1.2D, -40.0D, 2, 0L, 5, 1000L, Duration.ofSeconds(1), Duration.ofSeconds(1), 1000L, 6.0D);
    }
}
