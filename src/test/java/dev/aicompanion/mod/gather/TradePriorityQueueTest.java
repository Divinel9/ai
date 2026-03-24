package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradePriorityQueueTest {
    @Test
    void testEnqueueDequeue() {
        TradePriorityQueue queue = new TradePriorityQueue();

        queue.enqueue("emerald_trade", 3);
        queue.enqueue("mending_trade", 1);

        assertEquals("trade:priority_queue:item=mending_trade:priority=1", queue.emitCode(queue.dequeue()));
    }
}
