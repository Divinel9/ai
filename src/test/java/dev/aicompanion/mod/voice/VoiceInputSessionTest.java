package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class VoiceInputSessionTest {
    @Test
    void completeWithinFiveSecondsIsNotTimedOut() {
        VoiceInputSession session = new VoiceInputSession();
        UUID playerUuid = UUID.randomUUID();
        session.start(playerUuid, 1000L);

        assertFalse(session.isTimedOut(playerUuid, 6000L, 8000L));
    }

    @Test
    void completeAfterTenSecondsIsTimedOut() {
        VoiceInputSession session = new VoiceInputSession();
        UUID playerUuid = UUID.randomUUID();
        session.start(playerUuid, 1000L);

        assertTrue(session.isTimedOut(playerUuid, 11_000L, 8000L));
    }

    @Test
    void completeWithoutStartReturnsFalse() {
        VoiceInputSession session = new VoiceInputSession();

        assertFalse(session.complete(UUID.randomUUID(), 1000L));
    }
}
