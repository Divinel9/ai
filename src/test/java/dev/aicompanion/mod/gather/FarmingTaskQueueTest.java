package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingTaskQueueTest {
    @Test
    void testEnqueueDequeue() {
        FarmingTaskQueue queue = new FarmingTaskQueue();

        assertTrue(queue.enqueue("harvest", new BlockPos(1, 64, 1), 1));
        assertTrue(queue.enqueue("replant", new BlockPos(2, 64, 2), 2));

        assertEquals("harvest", queue.dequeue().taskType());
        assertEquals("replant", queue.dequeue().taskType());
    }
}
