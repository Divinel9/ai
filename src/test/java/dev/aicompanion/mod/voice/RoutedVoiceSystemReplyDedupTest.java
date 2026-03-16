package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RoutedVoiceSystemReplyDedupTest {
    @Test
    void suppressesRepeatedReplyInsideCooldownWindow() {
        long now = System.currentTimeMillis();

        assertTrue(RoutedVoiceSystem.shouldSuppressDuplicateReplyForTest("알겠어. 바로 갈게.", now - 500L, "알겠어. 바로 갈게.", now));
    }

    @Test
    void doesNotSuppressDifferentReplyText() {
        long now = System.currentTimeMillis();

        assertFalse(RoutedVoiceSystem.shouldSuppressDuplicateReplyForTest("알겠어. 바로 갈게.", now - 500L, "알겠어. 바로 처리할게.", now));
    }

    @Test
    void doesNotSuppressExpiredReply() {
        long now = System.currentTimeMillis();

        assertFalse(RoutedVoiceSystem.shouldSuppressDuplicateReplyForTest("알겠어. 바로 갈게.", now - 5000L, "알겠어. 바로 갈게.", now));
    }
}