package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class LearningPriorityQueueTest {
    @Test
    void testHighestPriorityReturned() {
        LearningPriorityQueue queue = new LearningPriorityQueue();
        queue.updatePriority("building", 0.4f);
        queue.updatePriority("mining", 0.8f);

        assertEquals("mining", queue.getHighestPriority(null));
    }
}
