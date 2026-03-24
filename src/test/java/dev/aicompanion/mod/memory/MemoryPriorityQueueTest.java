package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryPriorityQueueTest {

    @Test
    void testPriorityOrdering() {
        MemoryPriorityQueue queue = new MemoryPriorityQueue();
        MemoryEvent low = new MemoryEvent(MemoryEventType.OBSERVATION, "routine", 1, 10L, BlockPos.ORIGIN);
        MemoryEvent high = new MemoryEvent(MemoryEventType.HAZARD, "danger", 5, 20L, BlockPos.ORIGIN);

        queue.enqueue(low, 0.2F);
        queue.enqueue(high, 0.9F);

        assertEquals(high, queue.dequeue());
    }
}
