package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

final class AnimalEventBus {
    static final int MAX_EVENTS = 32;

    private final Deque<String> events = new ArrayDeque<>();

    void publish(String eventType, String animalType) {
        if (this.events.size() >= MAX_EVENTS) {
            this.events.removeFirst();
        }
        this.events.addLast(normalize(eventType) + ":" + normalize(animalType));
    }

    int size() {
        return this.events.size();
    }

    String latest() {
        return this.events.isEmpty() ? "none:animal" : this.events.getLast();
    }

    String emitCode() {
        return "animal:event_bus:size=" + size() + ":latest=" + latest();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
