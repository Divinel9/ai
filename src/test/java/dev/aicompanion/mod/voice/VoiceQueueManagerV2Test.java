package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceQueueManagerV2Test {
    @Test
    void testSpeechLockMutex() {
        VoiceQueueManager manager = new VoiceQueueManager();
        assertTrue(manager.acquireSpeechLock(10L));
        assertFalse(manager.acquireSpeechLock(20L));
        manager.releaseSpeechLock();
        assertTrue(manager.acquireSpeechLock(30L));
    }
}
