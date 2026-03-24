package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class VoiceReplyCacheTest {
    @Test
    void suppressesExactRepeatWithinTtl() {
        VoiceReplyCache cache = new VoiceReplyCache(5, 30_000L);
        UUID playerUuid = UUID.randomUUID();
        long now = 10_000L;
        cache.record(playerUuid, "알겠어 바로 갈게", now);

        assertTrue(cache.shouldSuppress(playerUuid, "알겠어 바로 갈게", now + 500L));
    }

    @Test
    void allowsRepeatAfterTtlExpires() {
        VoiceReplyCache cache = new VoiceReplyCache(5, 30_000L);
        UUID playerUuid = UUID.randomUUID();
        long now = 10_000L;
        cache.record(playerUuid, "알겠어 바로 갈게", now);

        assertFalse(cache.shouldSuppress(playerUuid, "알겠어 바로 갈게", now + 31_000L));
    }

    @Test
    void keepsDifferentReplyUnsuppressed() {
        VoiceReplyCache cache = new VoiceReplyCache(5, 30_000L);
        UUID playerUuid = UUID.randomUUID();
        long now = 10_000L;
        cache.record(playerUuid, "알겠어 바로 갈게", now);

        assertFalse(cache.shouldSuppress(playerUuid, "좋아 곧 도착해", now + 500L));
    }
}
