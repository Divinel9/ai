package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceQueueManagerTest {
    @Test void testQueueOverflow() {
        VoiceQueueManager manager = new VoiceQueueManager();
        manager.enqueue(new VoiceReplyRequest(null, null, "1", "ko-KR", true));
        manager.enqueue(new VoiceReplyRequest(null, null, "2", "ko-KR", true));
        manager.enqueue(new VoiceReplyRequest(null, null, "3", "ko-KR", true));
        manager.enqueue(new VoiceReplyRequest(null, null, "4", "ko-KR", true));
        assertEquals(3, manager.size());
    }

    @Test void testPriorityOrder() {
        VoiceQueueManager manager = new VoiceQueueManager();
        assertEquals(4, manager.getPriority(VoiceQueueManager.VoiceCategory.COMBAT));
        assertEquals(3, manager.getPriority(VoiceQueueManager.VoiceCategory.ALERT));
        assertEquals(2, manager.getPriority(VoiceQueueManager.VoiceCategory.NORMAL));
        assertEquals(1, manager.getPriority(VoiceQueueManager.VoiceCategory.MUMBLE));
    }
}
