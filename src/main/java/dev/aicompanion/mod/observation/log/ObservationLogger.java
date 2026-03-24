package dev.aicompanion.mod.observation.log;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class ObservationLogger {
    public static final int MAX_LOG_SIZE = 200;
    private final Deque<ObservationLogEntry> log = new ArrayDeque<>();

    public void append(String eventCode, long tick) {
        if (eventCode == null || eventCode.isBlank()) {
            return;
        }
        this.log.addFirst(new ObservationLogEntry(eventCode, Math.max(0L, tick)));
        while (this.log.size() > MAX_LOG_SIZE) {
            this.log.removeLast();
        }
    }

    public List<ObservationLogEntry> getLog(int count) {
        return this.log.stream().limit(Math.max(0, count)).toList();
    }

    public record ObservationLogEntry(String eventCode, long tick) {
    }
}
