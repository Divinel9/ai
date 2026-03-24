package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class TrustEventTracker {
    private static final int HISTORY_LIMIT = 16;

    private final Deque<TrustEvent> events = new ArrayDeque<>();

    public TrustEvent record(String type, double delta, long tick) {
        TrustEvent event = new TrustEvent(type == null ? "unknown" : type, delta, tick);
        this.events.addLast(event);
        while (this.events.size() > HISTORY_LIMIT) {
            this.events.removeFirst();
        }
        return event;
    }

    public double totalDelta() {
        return this.events.stream().mapToDouble(TrustEvent::delta).sum();
    }

    public List<TrustEvent> recent() {
        return List.copyOf(this.events);
    }

    public record TrustEvent(String type, double delta, long tick) {
    }
}
