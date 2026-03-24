package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DialoguePriorityQueueTest {
    @Test
    void testPriorityOrdering() {
        DialoguePriorityQueue queue = new DialoguePriorityQueue();
        queue.enqueue("low", ProactiveReportTrigger.ReportPriority.LOW);
        queue.enqueue("critical", ProactiveReportTrigger.ReportPriority.CRITICAL);
        assertEquals("critical", queue.dequeue());
    }

    @Test
    void testMessageExpiry() {
        DialoguePriorityQueue queue = new DialoguePriorityQueue();
        queue.enqueue("old", ProactiveReportTrigger.ReportPriority.LOW);
        queue.expireOldMessages(300L);
        assertEquals("", queue.dequeue());
    }
}
