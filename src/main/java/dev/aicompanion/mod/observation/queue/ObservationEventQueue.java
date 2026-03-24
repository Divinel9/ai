package dev.aicompanion.mod.observation.queue;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Queue;

public final class ObservationEventQueue {
    public static final int MAX_QUEUE_SIZE = 50;
    public static final int BATCH_PROCESS_SIZE = 5;
    private final Queue<ObservationEvent> critical = new ArrayDeque<>();
    private final PriorityQueue<ObservationEvent> normal = new PriorityQueue<>(Comparator.comparingInt(ObservationEvent::priority).reversed());

    public void enqueue(ObservationEvent event) {
        if (event == null) {
            return;
        }
        if (size() >= MAX_QUEUE_SIZE) {
            this.normal.poll();
        }
        if (event.priority() >= 100) {
            this.critical.add(event);
        } else {
            this.normal.add(event);
        }
    }

    public Optional<ObservationEvent> dequeueNext() {
        if (!this.critical.isEmpty()) {
            return Optional.of(this.critical.poll());
        }
        return Optional.ofNullable(this.normal.poll());
    }

    public int size() {
        return this.critical.size() + this.normal.size();
    }

    public record ObservationEvent(String code, int priority) {
    }
}
