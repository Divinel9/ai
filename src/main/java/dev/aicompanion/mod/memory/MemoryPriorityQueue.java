package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.PriorityQueue;

public final class MemoryPriorityQueue {
    public static final int QUEUE_MAX_SIZE = 100;
    public static final int MAX_QUEUE_SIZE = 256;

    private final PriorityQueue<PrioritizedMemory> queue = new PriorityQueue<>(
        Comparator.comparingDouble(PrioritizedMemory::priority)
            .thenComparingLong(entry -> entry.event().gameTime())
    );

    public void enqueue(MemoryEvent event, float priority) {
        if (event == null) {
            return;
        }
        this.queue.add(new PrioritizedMemory(event, priority));
        while (this.queue.size() > QUEUE_MAX_SIZE) {
            this.queue.poll();
        }
    }

    public void enqueue(MemoryEvent event) {
        if (event == null) {
            return;
        }
        double priority = Math.max(0.0D, event.importance());
        this.queue.add(new PrioritizedMemory(event, priority));
        while (this.queue.size() > MAX_QUEUE_SIZE) {
            this.queue.poll();
        }
    }

    public MemoryEvent dequeue() {
        PrioritizedMemory highest = this.queue.stream()
            .max(Comparator.comparingDouble(PrioritizedMemory::priority).thenComparingLong(entry -> entry.event().gameTime()))
            .orElse(null);
        if (highest == null) {
            return null;
        }
        this.queue.remove(highest);
        return highest.event();
    }

    public void clear() {
        this.queue.clear();
    }

    private record PrioritizedMemory(MemoryEvent event, double priority) {
    }
}
