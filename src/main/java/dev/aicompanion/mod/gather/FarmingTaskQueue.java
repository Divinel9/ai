package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.PriorityQueue;
import net.minecraft.util.math.BlockPos;

final class FarmingTaskQueue {
    static final int TASK_QUEUE_MAX_SIZE = 50;

    record FarmingQueuedTask(String taskType, BlockPos target, int priority, long sequence) {}

    private final PriorityQueue<FarmingQueuedTask> queue = new PriorityQueue<>(
        Comparator.<FarmingQueuedTask>comparingInt(FarmingQueuedTask::priority)
            .thenComparingLong(FarmingQueuedTask::sequence)
    );
    private long sequence;

    boolean enqueue(String taskType, BlockPos target, int priority) {
        if (this.queue.size() >= TASK_QUEUE_MAX_SIZE) {
            return false;
        }
        this.queue.add(new FarmingQueuedTask(
            taskType == null || taskType.isBlank() ? "task" : taskType,
            target == null ? BlockPos.ORIGIN : target.toImmutable(),
            Math.max(0, priority),
            this.sequence++
        ));
        return true;
    }

    FarmingQueuedTask dequeue() {
        return this.queue.poll();
    }

    int size() {
        return this.queue.size();
    }
}
