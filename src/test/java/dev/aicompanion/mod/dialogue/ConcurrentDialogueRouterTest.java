package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class ConcurrentDialogueRouterTest {
    @Test
    void createsIndependentSessionsPerPlayer() {
        ConcurrentDialogueRouter router = new ConcurrentDialogueRouter();
        router.getOrCreateSession(UUID.randomUUID(), 10L);
        router.getOrCreateSession(UUID.randomUUID(), 10L);
        router.getOrCreateSession(UUID.randomUUID(), 10L);
        assertEquals(3, router.activeSessionCount());
    }

    @Test
    void removesExpiredSessions() {
        ConcurrentDialogueRouter router = new ConcurrentDialogueRouter();
        router.getOrCreateSession(UUID.randomUUID(), 0L);
        router.cleanupExpired(700L);
        assertEquals(0, router.activeSessionCount());
    }

    @Test
    void sameUuidReusesSessionIdentity() {
        ConcurrentDialogueRouter router = new ConcurrentDialogueRouter();
        UUID playerUuid = UUID.randomUUID();
        ConcurrentDialogueRouter.DialogueSession first = router.getOrCreateSession(playerUuid, 10L);
        ConcurrentDialogueRouter.DialogueSession second = router.getOrCreateSession(playerUuid, 20L);
        assertEquals(first.playerUuid(), second.playerUuid());
        assertEquals(first.startTick(), second.startTick());
    }

    @Test
    void testConcurrentRequestQueuing() {
        ConcurrentDialogueRouter router = new ConcurrentDialogueRouter();
        String playerUuid = UUID.randomUUID().toString();
        router.queueConcurrentRequest(playerUuid, "안녕", 1L);
        router.queueConcurrentRequest(playerUuid, "다시", 2L);
        assertEquals(2, router.queuedRequestCount(playerUuid));
    }
}
