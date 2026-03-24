package dev.aicompanion.mod.event;

import dev.aicompanion.mod.memory.MemoryEventType;

/**
 * Fired when a new memory is recorded by the companion.
 * Contains the memory type, importance score, and content summary.
 */
public final class MemoryCreatedEvent extends CompanionEvent {
    private final MemoryEventType memoryType;
    private final int importance;
    private final String content;

    public MemoryCreatedEvent(String source, MemoryEventType memoryType, int importance, String content) {
        super(source, "memory_created", false);
        this.memoryType = memoryType;
        this.importance = importance;
        this.content = content;
    }

    public MemoryEventType getMemoryType() {
        return this.memoryType;
    }

    public int getImportance() {
        return this.importance;
    }

    public String getContent() {
        return this.content;
    }

    public boolean isHighImportance() {
        return this.importance >= 7;
    }

    @Override
    public String toString() {
        return "MemoryCreatedEvent[type=" + this.memoryType + ", importance=" + this.importance
                + ", content=" + this.content + "]";
    }
}
