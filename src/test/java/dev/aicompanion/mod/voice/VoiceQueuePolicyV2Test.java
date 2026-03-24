package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceQueuePolicyV2Test {
    @Test
    void testQueueDropPolicy() {
        assertTrue(VoiceQueuePolicy.shouldDropQueuedVoice(10, 20L, 90L));
        assertFalse(VoiceQueuePolicy.shouldDropQueuedVoice(1, 50L, 90L));
    }
}
