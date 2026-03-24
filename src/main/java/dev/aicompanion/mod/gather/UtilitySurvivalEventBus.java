package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalEventBus {
    static final int EVENT_KIND_MAP_SIZE = 40;
    static final int EVENT_HISTORY_SIZE = 80;

    record SurvivalEvent(String eventType, int priority, Map<String, Object> data, long tick) {}

    private int count;
    private String latest = "";
    private long latestTick;
    private final List<SurvivalEvent> events = new ArrayList<>();
    private final Map<String, Integer> countsByEvent = new LinkedHashMap<>();

    void publish(String eventType) {
        publish(eventType, 0L);
    }

    void publish(String eventType, long tick) {
        publish(eventType, 0, Map.of(), tick);
    }

    void publish(String eventType, int priority, Map<String, Object> data) {
        publish(eventType, priority, data, 0L);
    }

    void publish(String eventType, int priority, Map<String, Object> data, long tick) {
        this.count++;
        String normalizedEvent = normalize(eventType);
        SurvivalEvent event = new SurvivalEvent(normalizedEvent, Math.max(0, priority), data == null ? Map.of() : Map.copyOf(data), Math.max(0L, tick));
        this.latest = normalizedEvent;
        this.latestTick = event.tick();
        this.events.add(event);
        this.countsByEvent.merge(normalizedEvent, 1, Integer::sum);
        trimEvents();
        trimEventCounts();
    }

    List<SurvivalEvent> getRecentEvents(int count) {
        int safeCount = Math.max(0, count);
        if (safeCount <= 0 || events.isEmpty()) {
            return List.of();
        }
        int start = Math.max(0, events.size() - safeCount);
        return List.copyOf(events.subList(start, events.size()));
    }

    int getEventCount(String type) {
        return this.countsByEvent.getOrDefault(normalize(type), 0);
    }

    int clearOld(long maxAgeTicks, long currentTick) {
        int before = events.size();
        events.removeIf(event -> {
            boolean expired = Math.max(0L, currentTick - event.tick()) > Math.max(0L, maxAgeTicks);
            if (expired) {
                decrementEventCount(event.eventType());
            }
            return expired;
        });
        if (events.isEmpty()) {
            this.latest = "none";
            this.latestTick = 0L;
        } else {
            SurvivalEvent latestEvent = events.get(events.size() - 1);
            this.latest = latestEvent.eventType();
            this.latestTick = latestEvent.tick();
        }
        return before - events.size();
    }

    String emitCodeForEvent(String event, int total) {
        return "survival:event_bus:event=" + normalize(event) + ":total=" + Math.max(0, total);
    }

    String latest() {
        return this.latest;
    }

    long latestTick() {
        return Math.max(0L, this.latestTick);
    }

    int latestEventCount() {
        return this.countsByEvent.getOrDefault(normalize(this.latest), 0);
    }

    String emitCode() {
        { String __r = emitCode("", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:event_bus:size=" + this.events.size()
            + ":latest=" + normalize(this.latest)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + eventMode(normalizedContext)
            + ":focus=" + eventFocus(normalizedContext);
    }

    private void trimEvents() {
        while (this.events.size() > EVENT_HISTORY_SIZE) {
            SurvivalEvent removed = this.events.remove(0);
            decrementEventCount(removed.eventType());
        }
        if (this.events.isEmpty()) {
            this.latest = "none";
            this.latestTick = 0L;
        }
    }

    private void decrementEventCount(String eventType) {
        if (eventType == null || eventType.isBlank()) {
            return;
        }
        int next = this.countsByEvent.getOrDefault(eventType, 0) - 1;
        if (next <= 0) {
            this.countsByEvent.remove(eventType);
        } else {
            this.countsByEvent.put(eventType, next);
        }
    }

    private void trimEventCounts() {
        while (this.countsByEvent.size() > EVENT_KIND_MAP_SIZE) {
            String firstKey = this.countsByEvent.keySet().iterator().next();
            this.countsByEvent.remove(firstKey);
        }
    }

    private String eventMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "observe";
    }

    private String eventFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "farm", "harvest", "hunger")) {
            return "supplies";
        }
        return "events";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(Locale.ROOT);
    }
}
