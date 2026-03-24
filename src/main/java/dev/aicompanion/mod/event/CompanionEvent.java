package dev.aicompanion.mod.event;

import java.util.UUID;

/**
 * Base event class for all companion events.
 * Carries timestamp, source identifier, event type, and cancellation support.
 */
public class CompanionEvent {
    private final String eventId;
    private final long timestamp;
    private final String source;
    private final String type;
    private final boolean cancellable;
    private boolean cancelled;

    public CompanionEvent(String source, String type, boolean cancellable) {
        this.eventId = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
        this.source = source;
        this.type = type;
        this.cancellable = cancellable;
        this.cancelled = false;
    }

    public CompanionEvent(String source, String type) {
        this(source, type, false);
    }

    public String getEventId() {
        return this.eventId;
    }

    public long getTimestamp() {
        return this.timestamp;
    }

    public String getSource() {
        return this.source;
    }

    public String getType() {
        return this.type;
    }

    public boolean isCancellable() {
        return this.cancellable;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public boolean cancel() {
        if (!this.cancellable) {
            return false;
        }
        this.cancelled = true;
        return true;
    }

    @Override
    public String toString() {
        return this.type + "[id=" + this.eventId + ", source=" + this.source + "]";
    }
}
