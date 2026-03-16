package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class VoiceTranscriptDeduplicatorTest {
    private final VoiceTranscriptDeduplicator deduplicator = new VoiceTranscriptDeduplicator();

    @BeforeEach
    void setUp() {
        this.deduplicator.resetForTest();
    }

    @Test
    void normalizesWhitespaceCaseAndTrailingPunctuation() {
        assertEquals("동료야 따라와", VoiceTranscriptDeduplicator.normalizeTranscript("  동료야   따라와!! "));
        assertEquals("come here", VoiceTranscriptDeduplicator.normalizeTranscript("Come Here?"));
    }

    @Test
    void suppressesImmediateDuplicateTranscriptForSamePlayer() {
        UUID playerId = UUID.randomUUID();
        SpeechInput input = new SpeechInput("동료야 따라와", "ko-KR", 1.0D);

        assertFalse(this.deduplicator.shouldSuppress(playerId, input, 1_000L));
        assertTrue(this.deduplicator.shouldSuppress(playerId, new SpeechInput("동료야   따라와!", "ko-KR", 0.8D), 2_500L));
    }

    @Test
    void allowsDuplicateAgainAfterCooldown() {
        UUID playerId = UUID.randomUUID();
        SpeechInput input = new SpeechInput("동료야 따라와", "ko-KR", 1.0D);

        assertFalse(this.deduplicator.shouldSuppress(playerId, input, 1_000L));
        assertFalse(this.deduplicator.shouldSuppress(playerId, input, 3_500L));
    }

    @Test
    void doesNotSuppressDifferentTranscript() {
        UUID playerId = UUID.randomUUID();

        assertFalse(this.deduplicator.shouldSuppress(playerId, new SpeechInput("동료야 따라와", "ko-KR", 1.0D), 1_000L));
        assertFalse(this.deduplicator.shouldSuppress(playerId, new SpeechInput("동료야 멈춰", "ko-KR", 1.0D), 1_500L));
    }
}