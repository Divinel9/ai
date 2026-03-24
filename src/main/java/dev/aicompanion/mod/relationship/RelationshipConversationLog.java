package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class RelationshipConversationLog {
    private final Deque<ConversationEntry> entries = new ArrayDeque<>();

    public ConversationEntry record(String topic, boolean positive, long tick) {
        ConversationEntry entry = new ConversationEntry(topic == null ? "general" : topic, positive, tick);
        this.entries.addLast(entry);
        while (this.entries.size() > 32) {
            this.entries.removeFirst();
        }
        return entry;
    }

    public List<ConversationEntry> entries() {
        return List.copyOf(this.entries);
    }

    public record ConversationEntry(String topic, boolean positive, long tick) {
    }
}
