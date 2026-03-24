package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoicePriorityQueueV2Test {
    @Test
    void testVoiceCommandQueuing() {
        VoicePriorityQueue queue = new VoicePriorityQueue();
        queue.enqueueVoiceCommand("combat", TtsPriorityContext.COMBAT, 10L);
        assertEquals("combat", queue.dequeue().orElseThrow().text());
    }
}
