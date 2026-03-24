package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class UtilityEventBus {
    static final int MAX_EVENT_QUEUE = 50;
    static final int UNIFIED_EVENT_QUEUE_SIZE = 100;
    static final int EVENT_ROUTING_MAP_SIZE = 20;
    static final int EVENT_KIND_MAP_SIZE = 40;

    record RoutedEvent(String system, String event, long tick) {}

    private final Deque<RoutedEvent> events = new ArrayDeque<>();
    private final Map<String, Integer> countsBySystem = new LinkedHashMap<>();
    private final Map<String, Integer> countsByEvent = new LinkedHashMap<>();

    void publish(String event) {
        publish("utility", event, 0L);
    }

    void publish(String system, String event) {
        publish(system, event, 0L);
    }

    void publish(String system, String event, long tick) {
        if (this.events.size() >= UNIFIED_EVENT_QUEUE_SIZE) {
            RoutedEvent removed = this.events.removeFirst();
            decrementSystemCount(removed.system());
            decrementEventCount(removed.event());
        }
        RoutedEvent routedEvent = new RoutedEvent(normalizeSystem(system), normalizeEvent(event), Math.max(0L, tick));
        this.events.addLast(routedEvent);
        this.countsBySystem.merge(routedEvent.system(), 1, Integer::sum);
        this.countsByEvent.merge(routedEvent.event(), 1, Integer::sum);
        trimSystemCounts();
        trimEventCounts();
    }

    String latest() {
        return this.events.isEmpty() ? "none" : this.events.getLast().event();
    }

    String emitCode() {
        return "utility:event_bus:size=" + this.events.size() + ":latest=" + latest();
    }

    String latestSystem() {
        return this.events.isEmpty() ? "utility" : this.events.getLast().system();
    }

    long latestTick() {
        return this.events.isEmpty() ? 0L : Math.max(0L, this.events.getLast().tick());
    }

    int latestEventCount() {
        return this.countsByEvent.getOrDefault(latest(), 0);
    }

    Map<String, Integer> snapshotCounts() {
        return Map.copyOf(this.countsBySystem);
    }

    String emitDetailedCode() {
        return "utility:event_bus:size="
            + this.events.size()
            + ":latest="
            + latest()
            + ":system="
            + latestSystem()
            + ":latest_tick="
            + latestTick()
            + ":event_count="
            + latestEventCount()
            + ":routes="
            + this.countsBySystem.size()
            + ":capacity="
            + UNIFIED_EVENT_QUEUE_SIZE;
    }

    private void decrementSystemCount(String system) {
        if (system == null || system.isBlank()) {
            return;
        }
        int next = this.countsBySystem.getOrDefault(system, 0) - 1;
        if (next <= 0) {
            this.countsBySystem.remove(system);
        } else {
            this.countsBySystem.put(system, next);
        }
    }

    private void decrementEventCount(String event) {
        if (event == null || event.isBlank()) {
            return;
        }
        int next = this.countsByEvent.getOrDefault(event, 0) - 1;
        if (next <= 0) {
            this.countsByEvent.remove(event);
        } else {
            this.countsByEvent.put(event, next);
        }
    }

    private void trimSystemCounts() {
        while (this.countsBySystem.size() > EVENT_ROUTING_MAP_SIZE) {
            String firstKey = this.countsBySystem.keySet().iterator().next();
            this.countsBySystem.remove(firstKey);
        }
    }

    private void trimEventCounts() {
        while (this.countsByEvent.size() > EVENT_KIND_MAP_SIZE) {
            String firstKey = this.countsByEvent.keySet().iterator().next();
            this.countsByEvent.remove(firstKey);
        }
    }

    private String normalizeSystem(String system) {
        return system == null || system.isBlank() ? "utility" : system.toLowerCase(Locale.ROOT);
    }

    private String normalizeEvent(String event) {
        return event == null || event.isBlank() ? "utility" : event.toLowerCase(Locale.ROOT);
    }
}
